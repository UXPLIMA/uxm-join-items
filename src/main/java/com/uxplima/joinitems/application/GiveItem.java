package com.uxplima.joinitems.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.application.port.Placeholders;
import com.uxplima.joinitems.application.port.PlayerItems;
import com.uxplima.joinitems.application.port.RegionLookup;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.SlotIndex;

public final class GiveItem {

    private final Definitions definitions;
    private final PlayerItems inventories;
    private final RegionLookup regions;
    private final Placeholders placeholders;

    public GiveItem(Definitions definitions, PlayerItems inventories, RegionLookup regions, Placeholders placeholders) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.regions = Objects.requireNonNull(regions, "regions");
        this.placeholders = Objects.requireNonNull(placeholders, "placeholders");
    }

    public sealed interface Outcome {

        record Given(ItemId id, SlotIndex slot) implements Outcome {}

        record NoSuchItem(ItemId id) implements Outcome {}

        record NotOnline(ItemId id) implements Outcome {}

        record OutsideRegion(ItemId id) implements Outcome {}

        record Guarded(ItemId id) implements Outcome {}

        record NoRoom(ItemId id) implements Outcome {}
    }

    public Outcome run(UUID player, ItemId id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");

        JoinItem item = definitions.find(id).orElse(null);
        if (item == null) {
            return new Outcome.NoSuchItem(id);
        }
        return give(player, item);
    }

    public Outcome give(UUID player, JoinItem item) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(item, "item");

        if (!inventories.isOnline(player)) {
            return new Outcome.NotOnline(item.id());
        }
        if (!item.regions().isEverywhere() && !item.regions().allows(regions.regionsOf(player))) {
            return new Outcome.OutsideRegion(item.id());
        }
        for (String guard : item.skipWhen()) {
            if (placeholders
                    .fill(player, guard)
                    .filter(filled -> JoinItem.stops(guard, filled))
                    .isPresent()) {
                return new Outcome.Guarded(item.id());
            }
        }
        return inventories
                .place(player, item)
                .<Outcome>map(slot -> new Outcome.Given(item.id(), slot))
                .orElseGet(() -> new Outcome.NoRoom(item.id()));
    }
}
