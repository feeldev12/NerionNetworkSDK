package me.feeldev.nerionnetwork.models;

import me.feeldev.nerionnetwork.internal.JsonObject;

import java.time.Instant;

/**
 * One thing that happened on the player's stream (chat, gift, follow, sub…), normalized: the same
 * shape for Kick, Twitch, YouTube and TikTok. From {@code GET /v1/live/events}.
 */
public final class LiveEvent {

    private final long seq;
    private final String id;
    private final LivePlatform platform;
    private final LiveEventKind kind;
    private final LiveUser user;
    private final Long amount;
    private final LiveGift gift;
    private final String message;
    private final String title;
    private final String rawType;
    private final Instant receivedAt;

    public LiveEvent(long seq, String id, LivePlatform platform, LiveEventKind kind, LiveUser user,
                     Long amount, LiveGift gift, String message, String title, String rawType,
                     Instant receivedAt) {
        this.seq = seq;
        this.id = id;
        this.platform = platform;
        this.kind = kind;
        this.user = user;
        this.amount = amount;
        this.gift = gift;
        this.message = message;
        this.title = title;
        this.rawType = rawType;
        this.receivedAt = receivedAt;
    }

    /** Position in the launcher's feed: strictly increasing across platforms. */
    public long getSeq() {
        return seq;
    }

    /** Stable id: the launcher never delivers the same event twice. */
    public String getId() {
        return id;
    }

    public LivePlatform getPlatform() {
        return platform;
    }

    public LiveEventKind getKind() {
        return kind;
    }

    /**
     * Who did it, or {@code null} for events without a viewer ({@link LiveEventKind#VIEWERS},
     * {@link LiveEventKind#LIVE_START}…).
     */
    public LiveUser getUser() {
        return user;
    }

    /**
     * The event's count-like value, or {@code null}: months subscribed, gifted subs, raid viewers,
     * new likes, viewers now, Kick kicks, Twitch bits, a YouTube Super Chat in approximate USD cents.
     */
    public Long getAmount() {
        return amount;
    }

    /** The gift of a {@link LiveEventKind#GIFT}, or {@code null}. */
    public LiveGift getGift() {
        return gift;
    }

    /** Chat text, or the message attached to a gift, sub or Super Chat; {@code null} when none. */
    public String getMessage() {
        return message;
    }

    /** Reward name, Super Chat price as shown, or stream title; {@code null} when none. */
    public String getTitle() {
        return title;
    }

    /** The platform's own event name, for platform-specific handling. */
    public String getRawType() {
        return rawType;
    }

    /** When the launcher received it. */
    public Instant getReceivedAt() {
        return receivedAt;
    }

    public static LiveEvent fromJson(JsonObject o) {
        JsonObject user = o.getOptionalObject("user");
        JsonObject gift = o.getOptionalObject("gift");
        Long seq = o.getOptionalLong("seq");
        Long at = o.getOptionalLong("at");
        return new LiveEvent(
                seq == null ? 0 : seq,
                o.getOptionalString("id"),
                LivePlatform.fromWire(o.getOptionalString("platform")),
                LiveEventKind.fromWire(o.getOptionalString("kind")),
                user == null ? null : LiveUser.fromJson(user),
                o.getOptionalLong("amount"),
                gift == null ? null : LiveGift.fromJson(gift),
                o.getOptionalString("message"),
                o.getOptionalString("title"),
                o.getOptionalString("rawType"),
                at == null ? null : Instant.ofEpochMilli(at));
    }
}
