package com.uxplima.joinitems.domain.action;

import java.util.Objects;

public sealed interface Action {

    record Engine(String line) implements Action {

        public Engine {
            Objects.requireNonNull(line, "line");
            line = line.strip();
            if (line.isBlank()) {
                throw new IllegalArgumentException("an engine action needs a line");
            }
        }
    }

    record SendToServer(String server) implements Action {

        public SendToServer {
            Objects.requireNonNull(server, "server");
            server = server.trim();
            if (server.isBlank()) {
                throw new IllegalArgumentException("a server action needs a server name");
            }
        }
    }

    record OpenMenu(String command) implements Action {

        public OpenMenu {
            Objects.requireNonNull(command, "command");
            String trimmed = command.trim();
            String stripped = trimmed.startsWith("/") ? trimmed.substring(1).trim() : trimmed;
            if (stripped.isBlank()) {
                throw new IllegalArgumentException("a command action needs a command");
            }
            command = stripped;
        }
    }
}
