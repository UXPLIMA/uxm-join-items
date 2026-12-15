package com.uxplima.joinitems.application;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.joinitems.application.port.ActionSink;
import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.domain.Interaction;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.action.Action;
import com.uxplima.uxmlib.common.KeyedCooldowns;

public final class ClickItem {

    private final Definitions definitions;
    private final KeyedCooldowns<ItemId> cooldowns;
    private final ActionSink sink;

    public ClickItem(Definitions definitions, KeyedCooldowns<ItemId> cooldowns, ActionSink sink) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public sealed interface Outcome {

        record Ran(ItemId id, int actions) implements Outcome {}

        record OnCooldown(ItemId id, Duration remaining) implements Outcome {}

        record NoSuchItem(ItemId id) implements Outcome {}

        record NothingBound(ItemId id) implements Outcome {}
    }

    public Outcome run(UUID player, ItemId id, Interaction interaction) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(interaction, "interaction");

        JoinItem item = definitions.find(id).orElse(null);
        if (item == null) {
            return new Outcome.NoSuchItem(id);
        }
        List<Action> actions = item.actionsFor(interaction);
        if (actions.isEmpty()) {
            return new Outcome.NothingBound(id);
        }
        Duration remaining = cooldowns.take(player, id, item.cooldown());
        if (!remaining.isZero()) {
            return new Outcome.OnCooldown(id, remaining);
        }
        for (Action action : actions) {
            sink.run(player, action);
        }
        return new Outcome.Ran(id, actions.size());
    }
}
