package com.uxplima.joinitems.domain;

import java.util.List;
import java.util.Objects;

public record Appearance(
        String material, String name, List<String> lore, int customModelData, boolean glow, boolean unbreakable) {

    public static final int NO_MODEL_DATA = -1;

    public Appearance {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lore, "lore");
        lore = List.copyOf(lore);
        material = material.trim();
        if (material.isBlank()) {
            throw new IllegalArgumentException("an item needs a material");
        }
        if (customModelData < NO_MODEL_DATA) {
            throw new IllegalArgumentException(
                    "a custom model data value must not be below " + NO_MODEL_DATA + ", got: " + customModelData);
        }
    }

    public boolean hasCustomModelData() {
        return customModelData != NO_MODEL_DATA;
    }
}
