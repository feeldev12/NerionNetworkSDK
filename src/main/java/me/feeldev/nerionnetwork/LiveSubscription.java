package me.feeldev.nerionnetwork;

import me.feeldev.nerionnetwork.internal.NetworkApiException;
import me.feeldev.nerionnetwork.models.LiveEvent;
import me.feeldev.nerionnetwork.models.LiveEvents;
import me.feeldev.nerionnetwork.models.LiveStatus;

import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A background listener for the player's stream events, from
 * {@link NerionNetworkClient#onLiveEvent(Consumer)}. It starts at "now" (no replay of earlier
 * events), keeps going across launcher hiccups, and stops on {@link #close()}.
 * <p>
 * The listener runs on this subscription's own thread, never on the game thread: hand the event
 * to the game thread yourself before touching the world (e.g. {@code server.execute(...)}).
 */
public final class LiveSubscription implements AutoCloseable {

    /** Under the launcher's 25 s cap, so a quiet stream costs one request every ~25 s. */
    static final Duration WAIT = Duration.ofSeconds(25);
    private static final long[] BACKOFF_MS = {1_000, 2_000, 5_000, 10_000, 30_000};

    /** The two calls a subscription needs; the client passes its own methods. */
    interface Source {
        LiveStatus status();

        LiveEvents eventsAfter(long after, Duration wait);
    }

    private final Source source;
    private final Consumer<LiveEvent> listener;
    private final Supplier<Boolean> connected;
    private final Logger log;
    private final Thread thread;
    private volatile boolean closed;

    LiveSubscription(Source source, Consumer<LiveEvent> listener, Supplier<Boolean> connected, Logger log) {
        this.source = source;
        this.listener = listener;
        this.connected = connected;
        this.log = log;
        this.thread = new Thread(this::run, "NerionNetwork-live");
        this.thread.setDaemon(true);
    }

    void start() {
        thread.start();
    }

    /** Stops listening. Safe to call more than once. */
    @Override
    public void close() {
        closed = true;
        thread.interrupt();
    }

    public boolean isClosed() {
        return closed;
    }

    private void run() {
        long after = -1;
        int failures = 0;
        while (!closed) {
            try {
                if (!connected.get()) {
                    pause(BACKOFF_MS[0]);
                    continue;
                }
                if (after < 0) {
                    after = source.status().getLatestSeq();
                }
                List<LiveEvent> events = source.eventsAfter(after, WAIT).getEvents();
                failures = 0;
                for (LiveEvent event : events) {
                    if (closed) {
                        return;
                    }
                    // The last event's seq, not the max with the old one: if the launcher's feed
                    // started over, following it beats asking forever for a seq it won't reach.
                    after = event.getSeq();
                    deliver(event);
                }
            } catch (NetworkApiException e) {
                if (e.getHttpStatus() == 404 || e.getHttpStatus() == 403) {
                    // An older launcher without /v1/live, or a token without live.read: retrying
                    // won't change that during this game.
                    log.warning("[NerionNetwork] Stream events aren't available from this launcher (" + e.getMessage() + ")");
                    closed = true;
                    return;
                }
                failures = backOff(failures, e);
            } catch (RuntimeException e) {
                if (closed) {
                    return;
                }
                failures = backOff(failures, e);
            }
        }
    }

    private void deliver(LiveEvent event) {
        try {
            listener.accept(event);
        } catch (RuntimeException e) {
            log.log(Level.WARNING, "[NerionNetwork] Live event listener failed on " + event.getKind(), e);
        }
    }

    private int backOff(int failures, RuntimeException cause) {
        long delay = BACKOFF_MS[Math.min(failures, BACKOFF_MS.length - 1)];
        if (failures == 0) {
            log.info("[NerionNetwork] Live events paused (" + cause.getMessage() + "), retrying");
        }
        pause(delay);
        return failures + 1;
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            closed = true;
        }
    }
}
