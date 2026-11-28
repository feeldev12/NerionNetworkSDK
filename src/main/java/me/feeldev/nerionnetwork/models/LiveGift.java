package me.feeldev.nerionnetwork.models;

import me.feeldev.nerionnetwork.internal.JsonObject;

/** The gift of a {@link LiveEventKind#GIFT} event. */
public final class LiveGift {

    private final String id;
    private final String name;
    private final int count;
    private final Long value;

    public LiveGift(String id, String name, int count, Long value) {
        this.id = id;
        this.name = name;
        this.count = count;
        this.value = value;
    }

    /** The platform's gift id, or {@code null}. */
    public String getId() {
        return id;
    }

    /** The gift's name as the platform shows it ("Rose", "Super Chat"…). */
    public String getName() {
        return name;
    }

    /** How many were sent at once (a TikTok streak arrives as one event with its final count). */
    public int getCount() {
        return count;
    }

    /** Platform currency per unit (TikTok: diamonds, Kick: kicks), or {@code null} when unknown. */
    public Long getValue() {
        return value;
    }

    static LiveGift fromJson(JsonObject o) {
        Integer count = o.getOptionalInt("count");
        return new LiveGift(o.getOptionalString("id"), o.getOptionalString("name"),
                count == null ? 1 : count, o.getOptionalLong("value"));
    }
}
