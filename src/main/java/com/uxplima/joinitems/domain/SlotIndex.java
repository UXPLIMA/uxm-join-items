package com.uxplima.joinitems.domain;

public record SlotIndex(int index) {

    public static final int MAXIMUM = 40;

    public SlotIndex {
        if (index < 0 || index > MAXIMUM) {
            throw new IllegalArgumentException("a slot must be between 0 and " + MAXIMUM + ", got: " + index);
        }
    }

    @Override
    public String toString() {
        return Integer.toString(index);
    }
}
