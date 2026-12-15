package com.uxplima.joinitems.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.inventory.ItemStack;

import com.uxplima.joinitems.adapter.ItemStamp;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.uxmlib.packet.item.ItemView;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class JoinItemView implements ItemView {

    private final BukkitPlayerItems items;
    private final Function<ItemId, Optional<JoinItem>> find;
    private final Function<UUID, Optional<Locale>> languageOf;
    private final Function<UUID, @Nullable String> nameOf;

    public JoinItemView(
            BukkitPlayerItems items,
            Function<ItemId, Optional<JoinItem>> find,
            Function<UUID, Optional<Locale>> languageOf,
            Function<UUID, @Nullable String> nameOf) {
        this.items = Objects.requireNonNull(items, "items");
        this.find = Objects.requireNonNull(find, "find");
        this.languageOf = Objects.requireNonNull(languageOf, "languageOf");
        this.nameOf = Objects.requireNonNull(nameOf, "nameOf");
    }

    @Override
    public ItemStack shownTo(UUID viewer, ItemStack real) {
        Optional<JoinItem> item = ItemStamp.idOf(real).flatMap(find);
        if (item.isEmpty()) {
            return real;
        }
        return languageOf
                .apply(viewer)
                .map(language -> items.worded(real, item.get(), language, nameOf.apply(viewer)))
                .orElse(real);
    }
}
