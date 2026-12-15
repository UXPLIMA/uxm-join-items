package com.uxplima.joinitems.application.port;

import java.util.UUID;

import com.uxplima.joinitems.domain.action.Action;

/**
 * Where an {@link Action} actually happens.
 *
 * <p>The port is the seam that makes the action model testable. The real implementation dispatches commands,
 * plays sounds and writes to a plugin messaging channel, none of which exists off a server; a recording fake
 * turns each action into one line a test can assert on, so every action type is covered without one.
 *
 * <p>An implementation switches over the sealed {@link Action} type with no default branch. That is the
 * contract: a new action type must break the build here rather than fall through and do nothing.
 */
public interface ActionSink {

    void run(UUID player, Action action);
}
