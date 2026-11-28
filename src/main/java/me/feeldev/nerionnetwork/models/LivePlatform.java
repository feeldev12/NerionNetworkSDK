package me.feeldev.nerionnetwork.models;

import java.util.Locale;

/** The streaming platform a {@link LiveEvent} or {@link LiveConnection} comes from. */
public enum LivePlatform {
    KICK, TWITCH, YOUTUBE, TIKTOK,
    /** A platform this SDK version doesn't know yet. Never throws — forward-compatible. */
    UNKNOWN;

    /** Wire values are lowercase ({@code "kick"}, {@code "tiktok"}…); null stays null. */
    public static LivePlatform fromWire(String value) {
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
