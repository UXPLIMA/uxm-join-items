package com.uxplima.joinitems.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.joinitems.application.ClearItems;
import com.uxplima.joinitems.application.GiveItem;
import com.uxplima.joinitems.application.GiveItems;
import com.uxplima.joinitems.application.message.Keys;
import com.uxplima.joinitems.application.port.ConfigurationReload;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmjoinitems", description = "Administer the join items")
public final class AdminCommand {

    public static final String KEY = "uxmjoinitems";

    private final ConfigurationReload configuration;
    private final GiveItem giveItem;
    private final GiveItems giveItems;
    private final ClearItems clearItems;
    private final Scheduler scheduler;
    private final Messages messages;
    private final String version;

    private final Supplier<List<HealthCheck>> health;
    private final LanguageChoices languageChoices;
    private final Supplier<LanguageSettings> languageSettings;

    public AdminCommand(
            ConfigurationReload configuration,
            GiveItem giveItem,
            GiveItems giveItems,
            ClearItems clearItems,
            Scheduler scheduler,
            Messages messages,
            String version,
            Supplier<List<HealthCheck>> health,
            LanguageChoices languageChoices,
            Supplier<LanguageSettings> languageSettings) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.giveItem = Objects.requireNonNull(giveItem, "giveItem");
        this.giveItems = Objects.requireNonNull(giveItems, "giveItems");
        this.clearItems = Objects.requireNonNull(clearItems, "clearItems");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.health = Objects.requireNonNull(health, "health");
        this.languageChoices = Objects.requireNonNull(languageChoices, "languageChoices");
        this.languageSettings = Objects.requireNonNull(languageSettings, "languageSettings");
    }

    @Subcommand("")
    @Permission("uxmjoinitems.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "give", fallbackName = "give", description = "Give one join item to a player")
    @Permission("uxmjoinitems.admin.give")
    public void give(
            Sender sender,
            @Arg("player") Player target,
            @Arg("item") @SuggestUsing(ItemIdSuggestions.KEY) String rawId) {
        ItemId id;
        try {
            id = new ItemId(rawId);
        } catch (IllegalArgumentException notAnId) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_ITEM, Text.placeholder("item", rawId));
            return;
        }

        scheduler.entity(target, () -> {
            switch (giveItem.run(target.getUniqueId(), id)) {
                case GiveItem.Outcome.Given given ->
                    messages.send(
                            sender.bukkit(),
                            Keys.ITEM_GIVEN,
                            Text.placeholder("item", given.id().value()),
                            Text.placeholder("player", target.getName()));
                case GiveItem.Outcome.NoSuchItem missing ->
                    messages.send(
                            sender.bukkit(),
                            Keys.UNKNOWN_ITEM,
                            Text.placeholder("item", missing.id().value()));
                case GiveItem.Outcome.NotOnline ignored ->
                    messages.send(sender.bukkit(), Keys.TARGET_OFFLINE, Text.placeholder("player", target.getName()));
                case GiveItem.Outcome.OutsideRegion outside ->
                    messages.send(
                            sender.bukkit(),
                            Keys.OUTSIDE_REGION,
                            Text.placeholder("player", target.getName()),
                            Text.placeholder("item", outside.id().value()));
                case GiveItem.Outcome.Guarded guarded ->
                    messages.send(
                            sender.bukkit(),
                            Keys.GUARDED,
                            Text.placeholder("player", target.getName()),
                            Text.placeholder("item", guarded.id().value()));
                case GiveItem.Outcome.NoRoom full ->
                    messages.send(
                            sender.bukkit(),
                            Keys.NO_ROOM,
                            Text.placeholder("player", target.getName()),
                            Text.placeholder("item", full.id().value()));
            }
        });
    }

    @FromConfig(
            value = "giveall",
            fallbackName = "giveall",
            description = "Give a player every join item they may hold")
    @Permission("uxmjoinitems.admin.giveall")
    public void giveAll(Sender sender, @Arg("player") Player target) {
        scheduler.entity(target, () -> {
            GiveItems.Outcome outcome = giveItems.all(target.getUniqueId());
            messages.send(
                    sender.bukkit(),
                    Keys.ITEMS_GIVEN,
                    Text.placeholder("count", String.valueOf(outcome.given().size())),
                    Text.placeholder("player", target.getName()));
        });
    }

    @FromConfig(value = "clear", fallbackName = "clear", description = "Take every join item off a player")
    @Permission("uxmjoinitems.admin.clear")
    public void clear(Sender sender, @Arg("player") Player target) {
        scheduler.entity(target, () -> {
            int removed = clearItems.run(target.getUniqueId());
            messages.send(
                    sender.bukkit(),
                    Keys.ITEMS_CLEARED,
                    Text.placeholder("count", String.valueOf(removed)),
                    Text.placeholder("player", target.getName()));
        });
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Read the configuration and the content again")
    @Permission("uxmjoinitems.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        int items;
        try {
            items = configuration.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(
                sender.bukkit(),
                Keys.RELOADED,
                Text.placeholder("items", String.valueOf(items)),
                Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Read the version this server runs")
    @Permission("uxmjoinitems.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(
            value = "doctor",
            fallbackName = "doctor",
            description = "Say how this plugin is, in one line per thing that can be wrong")
    @Permission("uxmjoinitems.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.placeholder("check", entry.name()),
                    Text.placeholder("said", entry.result().message()));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }

    @FromConfig(
            value = "lang",
            fallbackName = "lang",
            description = "Say what language this player reads, and what else this server has")
    @Permission("uxmjoinitems.language")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = languagePlayer(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", availableLanguages(player)));
    }

    @FromConfig(
            value = "lang-set",
            fallbackName = "lang set",
            description = "Read this plugin in one language, whatever the client is set to")
    @Permission("uxmjoinitems.language")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = languagePlayer(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = languageChoices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", availableLanguages(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        languageChoices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @FromConfig(
            value = "lang-reset",
            fallbackName = "lang reset",
            description = "Follow the client again, as a player who never chose anything does")
    @Permission("uxmjoinitems.language")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = languagePlayer(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        languageChoices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set the language another player reads")
    @Permission("uxmjoinitems.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer().set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear the language another player chose")
    @Permission("uxmjoinitems.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer().reset(sender.bukkit(), name);
    }

    private LanguageOfAnotherPlayer anotherPlayer() {
        return new LanguageOfAnotherPlayer(
                messages, languageChoices, () -> languageSettings.get().forcedLocale());
    }

    private Component availableLanguages(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                languageChoices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = languageSettings.get().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }

    private Player languagePlayer(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
