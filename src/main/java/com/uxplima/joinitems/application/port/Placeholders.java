package com.uxplima.joinitems.application.port;

import java.util.Optional;
import java.util.UUID;

public interface Placeholders {

    Optional<String> fill(UUID player, String text);
}
