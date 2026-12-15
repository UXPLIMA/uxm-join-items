package com.uxplima.joinitems.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import com.uxplima.joinitems.adapter.ItemStamp;
import com.uxplima.joinitems.application.ClickItem;
import com.uxplima.joinitems.application.message.Keys;
import com.uxplima.joinitems.domain.Interaction;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class ItemClickListener implements Listener {

    private final ClickItem clickItem;
    private final Messages messages;

    public ItemClickListener(ClickItem clickItem, Messages messages) {
        this.clickItem = Objects.requireNonNull(clickItem, "clickItem");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Optional<ItemId> stamped = ItemStamp.idOf(event.getItem());
        if (stamped.isEmpty()) {
            return;
        }
        Optional<Interaction> interaction = interactionOf(event.getAction());
        if (interaction.isEmpty() || takenInTheAir(event)) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();
        ItemId id = stamped.get();

        switch (clickItem.run(player.getUniqueId(), id, interaction.get())) {
            case ClickItem.Outcome.Ran ignored -> {}
            case ClickItem.Outcome.OnCooldown waiting ->
                messages.send(
                        player,
                        Keys.ITEM_COOLDOWN,
                        Text.placeholder("seconds", seconds(waiting.remaining().toMillis())));
            case ClickItem.Outcome.NoSuchItem ignored -> {}
            case ClickItem.Outcome.NothingBound ignored -> {}
        }
    }

    private static boolean takenInTheAir(PlayerInteractEvent event) {
        Action action = event.getAction();
        return (action == Action.LEFT_CLICK_AIR || action == Action.RIGHT_CLICK_AIR)
                && event.useItemInHand() == Event.Result.DENY;
    }

    private static Optional<Interaction> interactionOf(Action action) {
        return switch (action) {
            case LEFT_CLICK_AIR, LEFT_CLICK_BLOCK -> Optional.of(Interaction.LEFT);
            case RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK -> Optional.of(Interaction.RIGHT);
            case PHYSICAL -> Optional.empty();
        };
    }

    private static String seconds(long millis) {
        return String.format(java.util.Locale.ROOT, "%.1f", millis / 1000.0d);
    }
}
