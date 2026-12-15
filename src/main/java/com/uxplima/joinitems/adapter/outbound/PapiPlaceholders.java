package com.uxplima.joinitems.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.joinitems.application.port.Placeholders;
import com.uxplima.uxmlib.hook.PlaceholderApi;

public final class PapiPlaceholders implements Placeholders {

    private final Server server;

    public PapiPlaceholders(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public Optional<String> fill(UUID player, String text) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(text, "text");
        if (!PlaceholderApi.isAvailable()) {
            return Optional.empty();
        }
        Player online = server.getPlayer(player);
        if (online == null) {
            return Optional.empty();
        }
        return Optional.of(PlaceholderApi.apply(online, text));
    }
}
