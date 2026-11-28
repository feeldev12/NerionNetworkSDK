package me.feeldev.nerionnetwork.models;

import me.feeldev.nerionnetwork.internal.Json;
import me.feeldev.nerionnetwork.internal.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Response from {@code GET /v1/live/status}: the player's connected channels. */
public final class LiveStatus {

    private final long latestSeq;
    private final List<LiveConnection> connections;

    public LiveStatus(long latestSeq, List<LiveConnection> connections) {
        this.latestSeq = latestSeq;
        this.connections = Collections.unmodifiableList(new ArrayList<>(connections));
    }

    /**
     * The {@link LiveEvent#getSeq()} of the newest event so far (0 when none). Pass it as the first
     * {@code after} of {@code getLiveEvents} to get only what comes next.
     */
    public long getLatestSeq() {
        return latestSeq;
    }

    /** Empty when the player hasn't connected any channel in the launcher. */
    public List<LiveConnection> getConnections() {
        return connections;
    }

    /** Whether any connected channel is streaming right now. */
    public boolean isAnyLive() {
        for (LiveConnection c : connections) {
            if (Boolean.TRUE.equals(c.isLive())) {
                return true;
            }
        }
        return false;
    }

    public static LiveStatus fromJson(String json) {
        JsonObject o = Json.parseObject(json);
        List<LiveConnection> list = new ArrayList<>();
        for (JsonObject c : o.getObjectList("connections")) {
            list.add(LiveConnection.fromJson(c));
        }
        Long seq = o.getOptionalLong("latestSeq");
        return new LiveStatus(seq == null ? 0 : seq, list);
    }
}
