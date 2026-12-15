package com.uxplima.joinitems.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.joinitems.application.port.PlayerItems;

public final class ClearItems {

    private final PlayerItems inventories;

    public ClearItems(PlayerItems inventories) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    public int run(UUID player) {
        Objects.requireNonNull(player, "player");
        if (!inventories.isOnline(player)) {
            return 0;
        }
        return inventories.clear(player);
    }
}
