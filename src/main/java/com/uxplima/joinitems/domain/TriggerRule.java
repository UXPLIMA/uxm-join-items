package com.uxplima.joinitems.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.joinitems.domain.action.Action;

public record TriggerRule(Trigger trigger, boolean enabled, Duration delay, List<Action> actions) {

    public TriggerRule {
        Objects.requireNonNull(trigger, "trigger");
        Objects.requireNonNull(delay, "delay");
        actions = List.copyOf(actions);
        if (delay.isNegative()) {
            throw new IllegalArgumentException("a delay must not be negative, got: " + delay);
        }
    }

    public static TriggerRule defaultFor(Trigger trigger) {
        return new TriggerRule(trigger, true, Duration.ZERO, List.of());
    }

    public static TriggerRule disabled(Trigger trigger) {
        return new TriggerRule(trigger, false, Duration.ZERO, List.of());
    }
}
