package com.uxplima.joinitems.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

import com.uxplima.joinitems.adapter.ItemStamp;
import com.uxplima.joinitems.application.port.PlayerItems;
import com.uxplima.joinitems.domain.Appearance;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.SlotIndex;
import com.uxplima.uxmlib.common.WarnOnce;
import com.uxplima.uxmlib.item.HeldItems;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class BukkitPlayerItems implements PlayerItems {

    private static final Material UNKNOWN_MATERIAL = Material.STONE;

    private final Server server;
    private final WarnOnce unknownMaterials;
    private final Supplier<Messages> messages;

    public BukkitPlayerItems(Server server, Logger logger, Supplier<Messages> messages) {
        this.server = Objects.requireNonNull(server, "server");
        this.messages = Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(logger, "logger");
        this.unknownMaterials = new WarnOnce(logger::warn);
    }

    @Override
    public boolean isOnline(UUID player) {
        Objects.requireNonNull(player, "player");
        return server.getPlayer(player) != null;
    }

    @Override
    public Optional<SlotIndex> place(UUID player, JoinItem item) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(item, "item");
        Player online = server.getPlayer(player);
        if (online == null) {
            return Optional.empty();
        }
        int slot = HeldItems.place(
                online.getInventory(),
                item.slot().index(),
                build(item, online),
                stack -> ItemStamp.idOf(stack).filter(item.id()::equals).isPresent());
        return slot < 0 ? Optional.empty() : Optional.of(new SlotIndex(slot));
    }

    @Override
    public int clear(UUID player) {
        Objects.requireNonNull(player, "player");
        Player online = server.getPlayer(player);
        if (online == null) {
            return 0;
        }
        PlayerInventory inventory = online.getInventory();
        int removed = 0;
        for (int index = 0; index <= SlotIndex.MAXIMUM; index++) {
            if (ItemStamp.isOurs(inventory.getItem(index))) {
                inventory.setItem(index, null);
                removed++;
            }
        }
        return removed;
    }

    public ItemStack worded(ItemStack real, JoinItem item, Locale locale, @Nullable String viewerName) {
        Objects.requireNonNull(real, "real");
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(locale, "locale");
        Messages words = messages.get();
        ItemMeta drawn = worded(
                        item.appearance(),
                        ItemBuilder.of(real.getType()),
                        line -> line(words.renderLine(locale, viewerName, line)))
                .build()
                .getItemMeta();
        ItemStack shown = real.clone();
        shown.editMeta(meta -> {
            meta.displayName(drawn.displayName());
            meta.lore(drawn.lore());
        });
        return shown;
    }

    public ItemStack build(JoinItem item, Player holder) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(holder, "holder");
        Appearance appearance = item.appearance();

        ItemBuilder builder = ItemBuilder.of(materialOf(appearance.material()))
                .glow(appearance.glow())
                .unbreakable(appearance.unbreakable());
        worded(appearance, builder, line -> line(messages.get().renderLine(holder, line)));
        if (appearance.hasCustomModelData()) {
            builder.customModelData(appearance.customModelData());
        }

        ItemStack stack = builder.vanillaTooltip(false).build();
        ItemStamp.write(stack, item.id());
        return stack;
    }

    private static ItemBuilder worded(Appearance appearance, ItemBuilder builder, Function<String, Component> draw) {
        if (!appearance.name().isEmpty()) {
            builder.name(draw.apply(appearance.name()));
        }
        if (!appearance.lore().isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (String line : appearance.lore()) {
                lines.add(draw.apply(line));
            }
            builder.lore(lines);
        }
        return builder;
    }

    private static Component line(Component drawn) {
        return drawn.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private Material materialOf(String name) {
        @Nullable Material matched = Material.matchMaterial(name);
        if (matched != null) {
            return matched;
        }
        unknownMaterials.warn(name, "This server has no material called '" + name + "'; using " + UNKNOWN_MATERIAL);
        return UNKNOWN_MATERIAL;
    }
}
