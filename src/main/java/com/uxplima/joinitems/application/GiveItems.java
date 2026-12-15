package com.uxplima.joinitems.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.joinitems.application.port.ActionSink;
import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.Trigger;
import com.uxplima.joinitems.domain.TriggerRule;
import com.uxplima.joinitems.domain.action.Action;

public final class GiveItems {

    private final Definitions definitions;
    private final GiveItem giveItem;
    private final ActionSink sink;

    public GiveItems(Definitions definitions, GiveItem giveItem, ActionSink sink) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.giveItem = Objects.requireNonNull(giveItem, "giveItem");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public record Outcome(List<ItemId> given, List<ItemId> refused, boolean triggerWasEnabled) {

        public Outcome {
            given = List.copyOf(given);
            refused = List.copyOf(refused);
        }
    }

    public Outcome run(UUID player, Trigger trigger) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(trigger, "trigger");

        TriggerRule rule = definitions.rule(trigger);
        if (!rule.enabled()) {
            return new Outcome(List.of(), List.of(), false);
        }

        List<JoinItem> wanted = new ArrayList<>();
        for (JoinItem item : definitions.items()) {
            if (item.respondsTo(trigger)) {
                wanted.add(item);
            }
        }
        Outcome outcome = place(player, wanted, true);

        for (Action action : rule.actions()) {
            sink.run(player, action);
        }
        return outcome;
    }

    public Outcome all(UUID player) {
        Objects.requireNonNull(player, "player");
        return place(player, definitions.items(), false);
    }

    private Outcome place(UUID player, List<JoinItem> items, boolean triggerWasEnabled) {
        List<ItemId> given = new ArrayList<>();
        List<ItemId> refused = new ArrayList<>();

        for (JoinItem item : items) {
            switch (giveItem.give(player, item)) {
                case GiveItem.Outcome.Given placed -> given.add(placed.id());
                case GiveItem.Outcome.NoSuchItem missing -> refused.add(missing.id());
                case GiveItem.Outcome.NotOnline gone -> refused.add(gone.id());
                case GiveItem.Outcome.OutsideRegion outside -> refused.add(outside.id());
                case GiveItem.Outcome.Guarded guarded -> refused.add(guarded.id());
                case GiveItem.Outcome.NoRoom full -> refused.add(full.id());
            }
        }
        return new Outcome(given, refused, triggerWasEnabled);
    }
}
