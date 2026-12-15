package com.uxplima.joinitems.adapter.outbound;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import com.uxplima.joinitems.adapter.outbound.PluginSettings.Snapshot;
import com.uxplima.joinitems.application.port.ActionSink;
import com.uxplima.joinitems.domain.action.Action;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class BukkitActionSink implements ActionSink {

    private static final String CONNECT = "Connect";

    private static final String PLAYER_PLACEHOLDER = "player";

    private final Server server;
    private final Messages messages;
    private final Plugin plugin;
    private final Scheduler scheduler;
    private final PluginSettings settings;
    private final Logger logger;
    private final Wallet wallet;
    private final Styler styler;

    public BukkitActionSink(
            Server server,
            Plugin plugin,
            Scheduler scheduler,
            PluginSettings settings,
            Logger logger,
            Messages messages,
            Styler styler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.server = Objects.requireNonNull(server, "server");
        this.wallet = BridgedWallet.ofServer(Economies.vault(), System.getLogger(plugin.getName()));
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public void run(UUID player, Action action) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(action, "action");

        @Nullable Player online = server.getPlayer(player);
        if (online == null) {
            return;
        }

        switch (action) {
            case Action.Engine engine -> scheduler.entity(online, () -> fire(online, engine.line()));
            case Action.SendToServer transfer -> fill(transfer.server(), online).ifPresent(to -> connect(online, to));
            case Action.OpenMenu menu -> openMenu(online, menu);
        }
    }

    private void fire(Player online, String line) {
        try {
            Optional<String> named = fill(line, online);
            if (named.isPresent()) {
                ActionList.parse(List.of(named.get())).run(contextFor(online));
            }
        } catch (IllegalArgumentException unreadable) {
            logger.warn("This action cannot be read, so it did nothing: {} ({})", line, unreadable.getMessage());
        } catch (ActionCostException unaffordable) {
            logger.debug(
                    "This action asked for a cost the player could not pay: {} ({})", line, unaffordable.getMessage());
        }
    }

    private ActionContext contextFor(Player online) {
        return ActionContext.builder(Operands.standard())
                .style(line -> styler.tokens(line, messages.localeOf(online)))
                .words(path -> words(online, online, path))
                .perReader(
                        (each, path) -> words(each, online, path),
                        (each, line) -> styler.tokens(line, messages.localeOf(each)))
                .player(online)
                .broadcast(server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(online::performCommand)
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .later(takesTheBarDown(online))
                .build();
    }

    private String words(Audience reader, Player subject, String path) {
        return MiniMessage.miniMessage()
                .serialize(messages.render(
                        reader,
                        MessageKey.of(path, path),
                        Placeholder.unparsed(PLAYER_PLACEHOLDER, subject.getName())));
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }

    private void openMenu(Player online, Action.OpenMenu action) {
        scheduler.entity(online, () -> {
            online.closeInventory();
            fill(action.command(), online).ifPresent(online::performCommand);
        });
    }

    private void connect(Player online, String target) {
        Snapshot snapshot = settings.current();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeUTF(CONNECT);
            out.writeUTF(target);
        } catch (IOException impossible) {
            logger.warn("Cannot build the proxy message for '{}'", target, impossible);
            return;
        }
        scheduler.entity(online, () -> online.sendPluginMessage(plugin, snapshot.proxyChannel(), bytes.toByteArray()));
    }

    private Optional<String> fill(String text, Player online) {
        Optional<String> named = NameFill.into(text, online.getName());
        if (named.isEmpty()) {
            logger.warn("{} is not a name an account can have, so this action was skipped: {}", online.getName(), text);
        }
        return named;
    }
}
