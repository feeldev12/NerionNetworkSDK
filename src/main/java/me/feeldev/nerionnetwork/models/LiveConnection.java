package me.feeldev.nerionnetwork.models;

import me.feeldev.nerionnetwork.internal.JsonObject;

/** One channel the player connected in the launcher (Streaming → En vivo). */
public final class LiveConnection {

    private final LivePlatform platform;
    private final String channel;
    private final LiveConnectionState state;
    private final Boolean live;
    private final String error;
    private final Long viewers;

    public LiveConnection(LivePlatform platform, String channel, LiveConnectionState state,
                          Boolean live, String error, Long viewers) {
        this.platform = platform;
        this.channel = channel;
        this.state = state;
        this.live = live;
        this.error = error;
        this.viewers = viewers;
    }

    public LivePlatform getPlatform() {
        return platform;
    }

    /** Channel name or handle, as the player entered it. */
    public String getChannel() {
        return channel;
    }

    public LiveConnectionState getState() {
        return state;
    }

    /** Whether the channel is streaming right now; {@code null} until the launcher knows. */
    public Boolean isLive() {
        return live;
    }

    /** Why the connection failed or is retrying, or {@code null}. Human text: don't parse it. */
    public String getError() {
        return error;
    }

    /** Concurrent viewers while live, or {@code null}. */
    public Long getViewers() {
        return viewers;
    }

    static LiveConnection fromJson(JsonObject o) {
        return new LiveConnection(
                LivePlatform.fromWire(o.getOptionalString("platform")),
                o.getOptionalString("channel"),
                LiveConnectionState.fromWire(o.getOptionalString("state")),
                o.getOptionalBoolean("live"),
                o.getOptionalString("error"),
                o.getOptionalLong("viewers"));
    }
}
