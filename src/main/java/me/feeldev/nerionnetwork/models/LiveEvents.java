package me.feeldev.nerionnetwork.models;

import me.feeldev.nerionnetwork.internal.Json;
import me.feeldev.nerionnetwork.internal.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Response from {@code GET /v1/live/events}: events after the {@code after} you passed, oldest first. */
public final class LiveEvents {

    private final List<LiveEvent> events;
    private final long latestSeq;

    public LiveEvents(List<LiveEvent> events, long latestSeq) {
        this.events = Collections.unmodifiableList(new ArrayList<>(events));
        this.latestSeq = latestSeq;
    }

    /** Oldest first; empty when nothing happened within the wait. */
    public List<LiveEvent> getEvents() {
        return events;
    }

    /** Pass this as the next {@code after}. */
    public long getLatestSeq() {
        return latestSeq;
    }

    public static LiveEvents fromJson(String json) {
        JsonObject o = Json.parseObject(json);
        List<LiveEvent> list = new ArrayList<>();
        for (JsonObject e : o.getObjectList("events")) {
            list.add(LiveEvent.fromJson(e));
        }
        Long seq = o.getOptionalLong("latestSeq");
        return new LiveEvents(list, seq == null ? 0 : seq);
    }
}
