package me.feeldev.nerionnetwork.models;

import java.util.Locale;

/**
 * What happened on the stream, the same for every platform. Platform-specific detail is in
 * {@link LiveEvent#getRawType()}.
 */
public enum LiveEventKind {
    /** A chat message ({@link LiveEvent#getMessage()}). */
    CHAT,
    /**
     * A gift: TikTok gifts, Kick kicks, Twitch bits, YouTube Super Chats, Stickers and Jewels
     * ({@link LiveEvent#getGift()}, {@link LiveEvent#getAmount()}).
     */
    GIFT,
    FOLLOW,
    /** A subscription or membership ({@link LiveEvent#getAmount()} = months, when known). */
    SUB,
    /** Gifted subscriptions ({@link LiveEvent#getAmount()} = how many). */
    GIFT_SUB,
    /** A raid ({@link LiveEvent#getAmount()} = viewers brought). */
    RAID,
    /** Likes ({@link LiveEvent#getAmount()} = new likes since the last like event). */
    LIKE,
    /** A channel-points reward ({@link LiveEvent#getTitle()} = reward name). */
    REWARD,
    SHARE,
    /** A viewer entered the stream (TikTok). */
    JOIN,
    LIVE_START,
    LIVE_END,
    /** Concurrent viewers, about once a minute ({@link LiveEvent#getAmount()} = viewers now). */
    VIEWERS,
    /** A kind this SDK version doesn't know yet. Never throws — forward-compatible. */
    UNKNOWN;

    /** Wire values are snake_case ({@code "gift_sub"}); null stays null. */
    public static LiveEventKind fromWire(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return UNKNOWN;
        }
    }
}
