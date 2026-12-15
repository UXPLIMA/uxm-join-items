package com.uxplima.joinitems.domain.action;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.action.ActionParser;
import com.uxplima.uxmlib.condition.action.ActionType;

public final class ActionSyntax {

    private static final double DEFAULT_FADE_IN_SECONDS = 0.5d;

    private static final double DEFAULT_STAY_SECONDS = 3.5d;
    private static final double DEFAULT_FADE_OUT_SECONDS = 1.0d;

    public static final List<String> OWN_TAGS = List.of("server", "menu");

    private ActionSyntax() {}

    public static Action parse(String line) {
        Objects.requireNonNull(line, "line");
        String trimmed = line.trim();
        if (!trimmed.startsWith("[")) {
            throw new IllegalArgumentException("an action must start with a tag such as [player], got: " + trimmed);
        }
        int close = trimmed.indexOf(']');
        if (close < 0) {
            throw new IllegalArgumentException("the tag is not closed, got: " + trimmed);
        }
        String tag = trimmed.substring(1, close).trim().toLowerCase(Locale.ROOT);
        String rest = trimmed.substring(close + 1).trim();

        return switch (tag) {
            case "server" -> new Action.SendToServer(rest);
            case "menu" -> new Action.OpenMenu(rest);
            case "title" -> engine(asSubtitle(rest));
            default -> engine(trimmed);
        };
    }

    private static Action.Engine engine(String line) {
        try {
            var unused = ActionParser.parse(line);
        } catch (IllegalArgumentException refused) {
            throw new IllegalArgumentException(
                    refused.getMessage() + ". This plugin has " + OWN_TAGS + " of its own, and the engine has "
                            + engineTags(),
                    refused);
        }
        return new Action.Engine(line);
    }

    private static List<String> engineTags() {
        return Arrays.stream(ActionType.values()).map(ActionType::prefix).toList();
    }

    private static String asSubtitle(String rest) {
        String[] parts = rest.split("\\|", -1);
        if (parts.length > 5) {
            throw new IllegalArgumentException(
                    "a title takes at most title|subtitle|fade-in|stay|fade-out, got: " + rest);
        }
        String head = parts[0].trim();
        String under = parts.length > 1 ? parts[1].trim() : "";
        if (head.isBlank() && under.isBlank()) {
            throw new IllegalArgumentException("a title action needs a title or a subtitle");
        }
        return "[subtitle] " + head + " | " + under + " "
                + seconds(parts, 2, "fade-in", DEFAULT_FADE_IN_SECONDS) + " "
                + seconds(parts, 3, "stay", DEFAULT_STAY_SECONDS) + " "
                + seconds(parts, 4, "fade-out", DEFAULT_FADE_OUT_SECONDS);
    }

    private static String seconds(String[] parts, int index, String name, double fallback) {
        if (parts.length <= index || parts[index].isBlank()) {
            return trimmed(fallback);
        }
        String text = parts[index];
        return trimmed(Durations.tryParse(text)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "the " + name + " must be a duration such as 500ms or 2s, got: " + text))
                        .toMillis()
                / 1000.0d);
    }

    private static String trimmed(double seconds) {
        return seconds == Math.rint(seconds) ? String.valueOf((long) seconds) : String.valueOf(seconds);
    }
}
