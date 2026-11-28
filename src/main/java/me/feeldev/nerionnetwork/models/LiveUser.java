package me.feeldev.nerionnetwork.models;

import me.feeldev.nerionnetwork.internal.JsonObject;

import java.util.Collections;
import java.util.List;

/** The viewer behind a {@link LiveEvent}: who chatted, gifted, followed… */
public final class LiveUser {

    private final String id;
    private final String name;
    private final String avatarUrl;
    private final List<String> badges;

    public LiveUser(String id, String name, String avatarUrl, List<String> badges) {
        this.id = id;
        this.name = name;
        this.avatarUrl = avatarUrl;
        this.badges = Collections.unmodifiableList(badges);
    }

    /** The platform's user id, or {@code null} when the platform doesn't give one. */
    public String getId() {
        return id;
    }

    /** Display name on the platform (not a Minecraft name). */
    public String getName() {
        return name;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    /**
     * Chat badges, the same names on every platform: {@code broadcaster}, {@code moderator},
     * {@code vip}, {@code subscriber} (YouTube members too), {@code founder} (also listed as
     * {@code subscriber}), {@code verified}. Empty when unknown.
     */
    public List<String> getBadges() {
        return badges;
    }

    public boolean hasBadge(String badge) {
        return badges.contains(badge);
    }

    static LiveUser fromJson(JsonObject o) {
        return new LiveUser(o.getOptionalString("id"), o.getOptionalString("name"),
                o.getOptionalString("avatar"), o.getStringList("badges"));
    }
}
