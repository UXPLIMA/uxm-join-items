package com.uxplima.joinitems.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import com.uxplima.joinitems.application.GiveItems;
import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.Trigger;
import com.uxplima.uxmlib.common.KeyedCooldowns;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class TriggerListener implements Listener {

    private final GiveItems giveItems;
    private final Definitions definitions;
    private final KeyedCooldowns<ItemId> cooldowns;
    private final Scheduler scheduler;

    public TriggerListener(
            GiveItems giveItems, Definitions definitions, KeyedCooldowns<ItemId> cooldowns, Scheduler scheduler) {
        this.giveItems = Objects.requireNonNull(giveItems, "giveItems");
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPlayedBefore()) {
            fire(player, Trigger.FIRST_JOIN);
        }
        fire(player, Trigger.JOIN);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        fire(event.getPlayer(), Trigger.RESPAWN);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        fire(event.getPlayer(), Trigger.WORLD_CHANGE);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.forget(event.getPlayer().getUniqueId());
    }

    private void fire(Player player, Trigger trigger) {
        Duration delay = definitions.rule(trigger).delay();
        Runnable give = () -> giveItems.run(player.getUniqueId(), trigger);
        if (delay.isZero()) {
            scheduler.entity(player, give);
        } else {
            scheduler.entityLater(player, delay, give);
        }
    }
}
