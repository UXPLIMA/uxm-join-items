package com.uxplima.joinitems.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.Trigger;
import com.uxplima.joinitems.domain.TriggerRule;

public interface Definitions {

    List<JoinItem> items();

    Optional<JoinItem> find(ItemId id);

    TriggerRule rule(Trigger trigger);
}
