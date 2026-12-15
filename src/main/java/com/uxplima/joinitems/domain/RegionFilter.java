package com.uxplima.joinitems.domain;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public record RegionFilter(Set<String> regions) {

    public static final RegionFilter ANYWHERE = new RegionFilter(Set.of());

    public RegionFilter {
        Objects.requireNonNull(regions, "regions");
        Set<String> folded = new LinkedHashSet<>();
        for (String region : regions) {
            Objects.requireNonNull(region, "region");
            String trimmed = region.trim().toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty()) {
                folded.add(trimmed);
            }
        }
        regions = Collections.unmodifiableSet(folded);
    }

    public boolean isEverywhere() {
        return regions.isEmpty();
    }

    public boolean allows(Set<String> here) {
        Objects.requireNonNull(here, "here");
        if (regions.isEmpty()) {
            return true;
        }
        for (String region : here) {
            if (regions.contains(region.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
