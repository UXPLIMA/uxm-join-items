package com.uxplima.joinitems.application;

import java.util.Objects;

import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.Restrictions;

public final class ItemRules {

    private final Definitions definitions;

    public ItemRules(Definitions definitions) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
    }

    public Restrictions of(ItemId id) {
        Objects.requireNonNull(id, "id");
        return definitions.find(id).map(item -> item.restrictions()).orElse(Restrictions.NONE);
    }
}
