package com.uxplima.joinitems.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.SlotIndex;

public interface PlayerItems {

    boolean isOnline(UUID player);

    Optional<SlotIndex> place(UUID player, JoinItem item);

    int clear(UUID player);
}
