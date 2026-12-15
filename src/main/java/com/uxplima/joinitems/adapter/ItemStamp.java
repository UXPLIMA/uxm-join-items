package com.uxplima.joinitems.adapter;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.uxmlib.item.Items;
import com.uxplima.uxmlib.item.Pdc;
import org.jspecify.annotations.Nullable;

public final class ItemStamp {

    public static final NamespacedKey KEY = new NamespacedKey("uxmjoinitems", "item");

    private ItemStamp() {}

    public static void write(ItemStack stack, ItemId id) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(id, "id");
        Items.editPdc(stack, pdc -> pdc.set(KEY, PersistentDataType.STRING, id.value()));
    }

    public static Optional<ItemId> idOf(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> raw = Pdc.read(stack).get(KEY, PersistentDataType.STRING);
        if (raw.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new ItemId(raw.get()));
        } catch (IllegalArgumentException notAnId) {
            return Optional.empty();
        }
    }

    public static boolean isOurs(@Nullable ItemStack stack) {
        return idOf(stack).isPresent();
    }
}
