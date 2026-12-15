package com.uxplima.joinitems.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class ItemIdSuggestions implements SuggestionSource {

    public static final String KEY = "joinitems-ids";

    private final Definitions definitions;

    public ItemIdSuggestions(Definitions definitions) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String partial = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (JoinItem item : definitions.items()) {
            if (item.id().value().startsWith(partial)) {
                builder.suggest(item.id().value());
            }
        }
        return builder.buildFuture();
    }
}
