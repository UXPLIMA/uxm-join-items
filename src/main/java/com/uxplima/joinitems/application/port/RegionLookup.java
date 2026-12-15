package com.uxplima.joinitems.application.port;

import java.util.Set;
import java.util.UUID;

public interface RegionLookup {

    Set<String> regionsOf(UUID player);
}
