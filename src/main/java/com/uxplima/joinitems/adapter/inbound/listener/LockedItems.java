package com.uxplima.joinitems.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.inventory.ItemStack;

import com.uxplima.joinitems.adapter.ItemStamp;
import com.uxplima.joinitems.application.ItemRules;
import org.jspecify.annotations.Nullable;

public final class LockedItems {

    private final ItemRules rules;

    public LockedItems(ItemRules rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public boolean isLocked(@Nullable ItemStack stack) {
        return ItemStamp.idOf(stack)
                .map(rules::of)
                .filter(restrictions -> restrictions.locked())
                .isPresent();
    }
}
