package com.uxplima.joinitems.adapter.outbound;

import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.joinitems.application.port.RegionLookup;
import com.uxplima.uxmlib.hook.region.RegionHooks;
import com.uxplima.uxmlib.hook.region.RegionService;
import com.uxplima.uxmlib.hook.region.UxmGuardRegionService;
import com.uxplima.uxmlib.hook.region.WorldGuardRegionService;
import org.jspecify.annotations.Nullable;

public final class LibraryRegions implements RegionLookup {

    private final Server server;

    public LibraryRegions(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public Set<String> regionsOf(UUID player) {
        Objects.requireNonNull(player, "player");
        RegionHooks hooks = new RegionHooks();
        WorldGuardRegionService.find().ifPresent(hooks::register);
        UxmGuardRegionService.find().ifPresent(hooks::register);
        Optional<RegionService> regions = hooks.everyProvider();
        if (regions.isEmpty()) {
            return Set.of();
        }
        @Nullable Player online = server.getPlayer(player);
        if (online == null) {
            return Set.of();
        }
        @Nullable Location where = online.getLocation();
        if (where == null) {
            return Set.of();
        }
        Set<String> folded = new HashSet<>();
        for (String id : regions.get().regionsAt(where)) {
            folded.add(id.toLowerCase(Locale.ROOT));
        }
        return folded;
    }
}
