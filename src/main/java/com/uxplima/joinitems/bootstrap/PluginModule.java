package com.uxplima.joinitems.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.joinitems.adapter.inbound.command.AdminCommand;
import com.uxplima.joinitems.adapter.inbound.command.ItemIdSuggestions;
import com.uxplima.joinitems.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.joinitems.adapter.inbound.listener.ItemClickListener;
import com.uxplima.joinitems.adapter.inbound.listener.LanguageListener;
import com.uxplima.joinitems.adapter.inbound.listener.LockedItems;
import com.uxplima.joinitems.adapter.inbound.listener.TriggerListener;
import com.uxplima.joinitems.adapter.outbound.BukkitActionSink;
import com.uxplima.joinitems.adapter.outbound.BukkitPlayerItems;
import com.uxplima.joinitems.adapter.outbound.FileDefinitions;
import com.uxplima.joinitems.adapter.outbound.JoinItemView;
import com.uxplima.joinitems.adapter.outbound.LibraryRegions;
import com.uxplima.joinitems.adapter.outbound.PapiPlaceholders;
import com.uxplima.joinitems.adapter.outbound.PluginHealth;
import com.uxplima.joinitems.adapter.outbound.PluginSettings;
import com.uxplima.joinitems.application.ClearItems;
import com.uxplima.joinitems.application.ClickItem;
import com.uxplima.joinitems.application.GiveItem;
import com.uxplima.joinitems.application.GiveItems;
import com.uxplima.joinitems.application.ItemRules;
import com.uxplima.joinitems.application.message.Keys;
import com.uxplima.joinitems.application.port.ActionSink;
import com.uxplima.joinitems.application.port.ConfigurationReload;
import com.uxplima.joinitems.application.port.RegionLookup;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.Trigger;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandLine;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.KeyedCooldowns;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.item.HeldItemGuard;
import com.uxplima.uxmlib.packet.item.ItemViews;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String THEME_FOLDER = "uxmTheme";

    private static final String MESSAGES = "messages";

    private static final String[] SHIPPED_ITEMS = {"selector", "lobby", "cosmetics"};

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable LanguageResolver resolver;

    private @Nullable Languages languages;

    private com.uxplima.uxmlib.scheduler.@Nullable TaskHandle saveTask;

    private static final java.time.Duration SAVE_PERIOD = java.time.Duration.ofMinutes(5L);

    private final FileDefinitions definitions;

    private static final java.time.Duration LANGUAGE_WATCH = java.time.Duration.ofSeconds(1L);

    private @Nullable ItemViews itemViews;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.definitions = new FileDefinitions(dataFolder, settings, styler(), plugin.getSLF4JLogger());
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Scheduler scheduler = new PaperScheduler(plugin);
        this.languages = readLanguages();
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver languageResolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);
        this.resolver = languageResolver;
        LanguageChoices languageChoices = new LanguageChoices(
                this::foundLocales, languageResolver, settings.current().language());

        Messages messages = buildMessages(languageResolver);
        this.messages = messages;
        settings.afterReload(this::reloadMessages);

        plugin.getServer()
                .getMessenger()
                .registerOutgoingPluginChannel(plugin, settings.current().proxyChannel());

        BukkitPlayerItems inventories =
                new BukkitPlayerItems(plugin.getServer(), plugin.getSLF4JLogger(), () -> messages);
        RegionLookup regions = regionLookup();
        ActionSink sink = new BukkitActionSink(
                plugin.getServer(), plugin, scheduler, settings, plugin.getSLF4JLogger(), messages, styler());
        KeyedCooldowns<ItemId> cooldowns = KeyedCooldowns.create();

        GiveItem giveItem = new GiveItem(definitions, inventories, regions, new PapiPlaceholders(plugin.getServer()));
        GiveItems giveItems = new GiveItems(definitions, giveItem, sink);
        ClickItem clickItem = new ClickItem(definitions, cooldowns, sink);
        ClearItems clearItems = new ClearItems(inventories);
        ItemRules rules = new ItemRules(definitions);

        plugin.getServer()
                .getPluginManager()
                .registerEvents(new TriggerListener(giveItems, definitions, cooldowns, scheduler), plugin);
        plugin.getServer().getPluginManager().registerEvents(new ItemClickListener(clickItem, messages), plugin);
        plugin.getServer()
                .getPluginManager()
                .registerEvents(new HeldItemGuard(new LockedItems(rules)::isLocked), plugin);

        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(languageResolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());
        registerCommands(scheduler, messages, giveItem, giveItems, clearItems, languageChoices);
        ItemViews views = new ItemViews(
                plugin, scheduler, new JoinItemView(inventories, definitions::find, this::languageOf, viewer -> {
                    Player online = plugin.getServer().getPlayer(viewer);
                    return online == null ? null : online.getName();
                }));
        views.followLanguage(holder -> messages.localeOf(holder).toLanguageTag(), LANGUAGE_WATCH);
        views.install();
        this.itemViews = views;
    }

    private Optional<Locale> languageOf(UUID viewer) {
        ItemViews views = itemViews;
        return views == null ? Optional.empty() : views.languageOf(viewer).map(Locale::forLanguageTag);
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        return java.util.List.of(PluginHealth.content(() -> definitions.items().size()));
    }

    void shutdown() {
        Operands.forgetEverything();
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        if (itemViews != null) {
            itemViews.uninstall();
            itemViews = null;
        }
        saveChoices();
        plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin);
    }

    private RegionLookup regionLookup() {
        return new LibraryRegions(plugin.getServer());
    }

    private void registerCommands(
            Scheduler scheduler,
            Messages messages,
            GiveItem giveItem,
            GiveItems giveItems,
            ClearItems clearItems,
            LanguageChoices languageChoices) {
        Path dataFolder = plugin.getDataFolder().toPath();
        ConfiguredCommands commands = ConfiguredCommands.load(dataFolder.resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(languageChoices))
                .suggestions(ItemIdSuggestions.KEY, new ItemIdSuggestions(definitions));

        if (!commands.isEnabled(AdminCommand.KEY, "uxmjoinitems")) {
            return;
        }
        AnnotatedCommands.register(
                plugin,
                new AdminCommand(
                        reload(),
                        giveItem,
                        giveItems,
                        clearItems,
                        scheduler,
                        messages,
                        plugin.getPluginMeta().getVersion(),
                        this::healthChecks,
                        languageChoices,
                        () -> settings.current().language()),
                resolvers,
                scheduler);
    }

    private ConfigurationReload reload() {
        return () -> {
            settings.reload();
            definitions.reload();
            return definitions.items().size();
        };
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private Messages buildMessages(LocaleSource locales) {
        return new Messages(loadCatalog(), locales);
    }

    private Locale defaultLocale() {
        return settings.current().language().defaultLocale();
    }

    private void reloadMessages() {
        if (messages == null) {
            return;
        }
        styler().reload(loadTheme());
        this.languages = readLanguages();
        reportLanguageProblems();
        LanguageResolver current = resolver;
        messages.reload(
                loadCatalog(),
                current == null ? LocaleSource.ofDefault(defaultLocale()) : current,
                Map.of(),
                TagResolver.empty());
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        Languages read = languages;
        if (read == null) {
            return;
        }
        for (String problem : read.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private MessageCatalog loadCatalog() {
        Languages read = languages;
        if (read == null) {
            read = readLanguages();
            this.languages = read;
        }
        return styler().style(read.catalog(), everyKey(), read.entries(), defaultLocale());
    }

    private java.util.Set<Locale> foundLocales() {
        Languages read = languages;
        return read == null ? java.util.Set.of(defaultLocale()) : read.locales();
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private static List<MessageKey> everyKey() {
        List<MessageKey> keys = new ArrayList<>(List.of(Keys.values()));
        keys.addAll(List.of(CommandLine.values()));
        return keys;
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
        for (String item : SHIPPED_ITEMS) {
            saveIfAbsent(dataFolder, "items/" + item + ".conf");
        }
        for (Trigger trigger : Trigger.values()) {
            saveIfAbsent(dataFolder, "events/" + trigger.id() + ".conf");
        }
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
