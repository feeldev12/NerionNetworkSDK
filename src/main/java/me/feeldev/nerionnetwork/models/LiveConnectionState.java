package me.feeldev.nerionnetwork.models;

import java.util.Locale;

/** State of the launcher's connection to one channel ({@link LiveConnection#getState()}). */
public enum LiveConnectionState {
    CONNECTING, CONNECTED, RECONNECTING, STOPPED,
    /** Won't retry: the channel doesn't exist or the platform needs a new login ({@link LiveConnection#getError()}). */
    FAILED,
    /** A state this SDK version doesn't know yet. Never throws — forward-compatible. */
    UNKNOWN;

    /** Wire values are snake_case ({@code "connected"}); null stays null. */
    public static LiveConnectionState fromWire(String value) {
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
