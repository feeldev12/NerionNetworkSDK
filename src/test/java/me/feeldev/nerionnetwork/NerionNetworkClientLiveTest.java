package me.feeldev.nerionnetwork;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import me.feeldev.nerionnetwork.models.LiveConnection;
import me.feeldev.nerionnetwork.models.LiveConnectionState;
import me.feeldev.nerionnetwork.models.LiveEvent;
import me.feeldev.nerionnetwork.models.LiveEventKind;
import me.feeldev.nerionnetwork.models.LiveEvents;
import me.feeldev.nerionnetwork.models.LivePlatform;
import me.feeldev.nerionnetwork.models.LiveStatus;
import me.feeldev.nerionnetwork.models.PingResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Stream events: status, the long-poll, and the background subscription. */
class NerionNetworkClientLiveTest {

    private static final String GIFT_EVENT = """
            {"seq": 8, "id": "tiktok-123", "platform": "tiktok", "kind": "gift",
             "user": {"id": "u1", "name": "Ana", "avatar": null, "badges": ["subscriber", "moderator"]},
             "amount": null,
             "gift": {"id": "5655", "name": "Rose", "count": 5, "value": 1},
             "message": null, "title": null, "rawType": "WebcastGiftMessage", "at": 1764000000000}
            """;

    private HttpServer server;
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private volatile Function<String, Reply> handler = uri -> new Reply(200, "{}");
    private NerionNetworkClient client;

    private record Reply(int status, String body) {}

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        client = new NerionNetworkClient(NerionNetworkConfig.builder()
                .credentialFile(new File("unused-credential-file.txt"))
                .build());
        client.connect("http://127.0.0.1:" + server.getAddress().getPort(), "test-token");
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void handle(HttpExchange exchange) throws IOException {
        String uri = exchange.getRequestURI().toString();
        requests.add(uri);
        Reply reply = handler.apply(uri);
        byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(reply.status(), bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    @Test
    void readsTheConnectedChannels() {
        handler = uri -> new Reply(200, """
                {"latestSeq": 41, "connections": [
                  {"platform": "kick", "channel": "ana", "state": "connected", "live": true,
                   "error": null, "retryInSecs": null, "viewers": 120},
                  {"platform": "youtube", "channel": "@ana", "state": "failed", "live": null,
                   "error": "channel not found", "retryInSecs": null, "viewers": null},
                  {"platform": "rumble", "channel": "x", "state": "dozing"}
                ]}
                """);

        LiveStatus status = client.getLiveStatus();

        assertEquals("/v1/live/status", requests.get(0));
        assertEquals(41, status.getLatestSeq());
        assertTrue(status.isAnyLive());
        LiveConnection kick = status.getConnections().get(0);
        assertEquals(LivePlatform.KICK, kick.getPlatform());
        assertEquals(LiveConnectionState.CONNECTED, kick.getState());
        assertEquals(120L, kick.getViewers());
        LiveConnection youtube = status.getConnections().get(1);
        assertEquals(LivePlatform.YOUTUBE, youtube.getPlatform());
        assertEquals(LiveConnectionState.FAILED, youtube.getState());
        assertNull(youtube.isLive());
        assertEquals("channel not found", youtube.getError());
        LiveConnection future = status.getConnections().get(2);
        assertEquals(LivePlatform.UNKNOWN, future.getPlatform());
        assertEquals(LiveConnectionState.UNKNOWN, future.getState());
    }

    @Test
    void readsAGiftEvent() {
        handler = uri -> new Reply(200, "{\"events\": [" + GIFT_EVENT + "], \"latestSeq\": 8}");

        LiveEvents events = client.getLiveEvents(7, Duration.ofSeconds(10));

        assertEquals("/v1/live/events?after=7&wait=10", requests.get(0));
        assertEquals(8, events.getLatestSeq());
        LiveEvent event = events.getEvents().get(0);
        assertEquals(8, event.getSeq());
        assertEquals("tiktok-123", event.getId());
        assertEquals(LivePlatform.TIKTOK, event.getPlatform());
        assertEquals(LiveEventKind.GIFT, event.getKind());
        assertEquals("Ana", event.getUser().getName());
        assertTrue(event.getUser().hasBadge("moderator"));
        assertEquals("Rose", event.getGift().getName());
        assertEquals(5, event.getGift().getCount());
        assertEquals(1L, event.getGift().getValue());
        assertNull(event.getAmount());
        assertEquals("WebcastGiftMessage", event.getRawType());
        assertEquals(Instant.ofEpochMilli(1764000000000L), event.getReceivedAt());
    }

    @Test
    void readsEventsWithoutAViewerAndUnknownKinds() {
        handler = uri -> new Reply(200, """
                {"events": [
                  {"seq": 1, "id": "a", "platform": "twitch", "kind": "gift_sub", "user": {"name": "Bo"},
                   "amount": 5, "rawType": "channel.subscription.gift", "at": 1},
                  {"seq": 2, "id": "b", "platform": "kick", "kind": "viewers", "user": null, "amount": 300,
                   "rawType": "viewers", "at": 2},
                  {"seq": 3, "id": "c", "platform": "kick", "kind": "poll_started", "rawType": "x", "at": 3}
                ], "latestSeq": 3}
                """);

        List<LiveEvent> events = client.getLiveEvents(0, Duration.ZERO).getEvents();

        assertEquals(LiveEventKind.GIFT_SUB, events.get(0).getKind());
        assertEquals(5L, events.get(0).getAmount());
        assertTrue(events.get(0).getUser().getBadges().isEmpty());
        assertEquals(LiveEventKind.VIEWERS, events.get(1).getKind());
        assertNull(events.get(1).getUser());
        assertEquals(LiveEventKind.UNKNOWN, events.get(2).getKind());
    }

    @Test
    void capsTheWaitAtTheLaunchersLimit() {
        handler = uri -> new Reply(200, "{\"events\": [], \"latestSeq\": 0}");

        client.getLiveEvents(-3, Duration.ofMinutes(5));

        assertEquals("/v1/live/events?after=0&wait=25", requests.get(0));
    }

    @Test
    void pingTellsWhetherTheLauncherHasLiveEvents() {
        assertTrue(PingResponse.fromJson("{\"apiVersion\": 1, \"capabilities\": [\"live\", \"p2p\"]}").supportsLive());
        assertFalse(PingResponse.fromJson("{\"apiVersion\": 1, \"capabilities\": [\"p2p\"]}").supportsLive());
    }

    @Test
    void subscriptionStartsFromNowAndFollowsTheFeed() throws InterruptedException {
        handler = uri -> {
            if (uri.equals("/v1/live/status")) {
                return new Reply(200, "{\"latestSeq\": 7, \"connections\": []}");
            }
            if (uri.startsWith("/v1/live/events?after=7&")) {
                return new Reply(200, "{\"events\": [" + GIFT_EVENT + "], \"latestSeq\": 8}");
            }
            sleepQuietly(200); // a quiet stream: the long-poll answers empty
            return new Reply(200, "{\"events\": [], \"latestSeq\": 8}");
        };
        LinkedBlockingQueue<LiveEvent> received = new LinkedBlockingQueue<>();

        try (LiveSubscription subscription = client.onLiveEvent(received::add)) {
            LiveEvent event = received.poll(5, TimeUnit.SECONDS);
            assertNotNull(event);
            assertEquals(8, event.getSeq());
            waitUntil(() -> requests.stream().anyMatch(r -> r.startsWith("/v1/live/events?after=8&")));
            assertFalse(subscription.isClosed());
        }
        assertEquals("/v1/live/status", requests.get(0));
        assertTrue(received.isEmpty());
    }

    @Test
    void aFailingListenerDoesNotStopTheSubscription() throws InterruptedException {
        handler = uri -> {
            if (uri.equals("/v1/live/status")) {
                return new Reply(200, "{\"latestSeq\": 0, \"connections\": []}");
            }
            if (uri.startsWith("/v1/live/events?after=0&")) {
                return new Reply(200, "{\"events\": [" + GIFT_EVENT.replace("\"seq\": 8", "\"seq\": 1")
                        + ", " + GIFT_EVENT.replace("\"seq\": 8", "\"seq\": 2") + "], \"latestSeq\": 2}");
            }
            sleepQuietly(200);
            return new Reply(200, "{\"events\": [], \"latestSeq\": 2}");
        };
        LinkedBlockingQueue<Long> seen = new LinkedBlockingQueue<>();

        try (LiveSubscription ignored = client.onLiveEvent(event -> {
            seen.add(event.getSeq());
            if (event.getSeq() == 1) {
                throw new IllegalStateException("listener bug");
            }
        })) {
            assertEquals(1L, seen.poll(5, TimeUnit.SECONDS));
            assertEquals(2L, seen.poll(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void subscriptionStopsOnALauncherWithoutLiveEvents() {
        handler = uri -> new Reply(404, "{\"error\": {\"code\": \"not_found\", \"message\": \"no route\"}}");

        LiveSubscription subscription = client.onLiveEvent(event -> { });

        waitUntil(subscription::isClosed);
        assertEquals(1, requests.size());
    }

    @Test
    void subscriptionWaitsForTheLauncherCredentials() {
        NerionNetworkClient notYet = new NerionNetworkClient(NerionNetworkConfig.builder()
                .credentialFile(new File("unused-credential-file.txt"))
                .build());

        try (LiveSubscription subscription = notYet.onLiveEvent(event -> { })) {
            sleepQuietly(300);
            assertFalse(subscription.isClosed());
            assertTrue(requests.isEmpty());
        }
    }

    private static void waitUntil(BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + 5_000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("condition not met in 5 s");
            }
            sleepQuietly(20);
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
