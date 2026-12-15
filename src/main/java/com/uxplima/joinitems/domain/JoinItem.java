package com.uxplima.joinitems.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.uxplima.joinitems.domain.action.Action;

public record JoinItem(
        ItemId id,
        SlotIndex slot,
        Appearance appearance,
        Set<Trigger> triggers,
        Restrictions restrictions,
        Duration cooldown,
        RegionFilter regions,
        List<String> skipWhen,
        List<Action> leftClick,
        List<Action> rightClick) {

    public JoinItem {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(appearance, "appearance");
        Objects.requireNonNull(restrictions, "restrictions");
        Objects.requireNonNull(regions, "regions");
        Objects.requireNonNull(cooldown, "cooldown");
        skipWhen = List.copyOf(skipWhen);
        triggers = Set.copyOf(triggers);
        leftClick = List.copyOf(leftClick);
        rightClick = List.copyOf(rightClick);
        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("a cooldown must not be negative, got: " + cooldown);
        }
    }

    public boolean isGuarded() {
        return !skipWhen.isEmpty();
    }

    public static boolean stops(String written, String filled) {
        Objects.requireNonNull(written, "written");
        Objects.requireNonNull(filled, "filled");
        if (written.equals(filled) && written.indexOf('%') >= 0) {
            return false;
        }
        String answer = filled.strip();
        return !(answer.isEmpty()
                || "0".equals(answer)
                || "-".equals(answer)
                || "false".equalsIgnoreCase(answer)
                || "no".equalsIgnoreCase(answer));
    }

    public boolean respondsTo(Trigger trigger) {
        Objects.requireNonNull(trigger, "trigger");
        return triggers.contains(trigger);
    }

    public List<Action> actionsFor(Interaction interaction) {
        Objects.requireNonNull(interaction, "interaction");
        return switch (interaction) {
            case LEFT -> leftClick;
            case RIGHT -> rightClick;
        };
    }

    public boolean hasAnyAction() {
        return !leftClick.isEmpty() || !rightClick.isEmpty();
    }
}
