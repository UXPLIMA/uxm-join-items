package com.uxplima.joinitems.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum Trigger {
    JOIN("join"),

    FIRST_JOIN("first-join"),

    RESPAWN("respawn"),

    WORLD_CHANGE("world-change");

    private final String id;

    Trigger(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<Trigger> byId(@Nullable String id) {
        if (id == null) {
            return Optional.empty();
        }
        String wanted = id.trim().toLowerCase(Locale.ROOT);
        for (Trigger trigger : values()) {
            if (trigger.id.equals(wanted)) {
                return Optional.of(trigger);
            }
        }
        return Optional.empty();
    }

    @Override
    public String toString() {
        return id;
    }
}
