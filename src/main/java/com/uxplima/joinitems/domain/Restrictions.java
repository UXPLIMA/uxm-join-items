package com.uxplima.joinitems.domain;

public record Restrictions(boolean locked) {

    public static final Restrictions NONE = new Restrictions(false);
}
