package com.uxplima.joinitems.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.domain.Appearance;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.RegionFilter;
import com.uxplima.joinitems.domain.Restrictions;
import com.uxplima.joinitems.domain.SlotIndex;
import com.uxplima.joinitems.domain.Trigger;
import com.uxplima.joinitems.domain.TriggerRule;
import com.uxplima.joinitems.domain.action.Action;
import com.uxplima.joinitems.domain.action.ActionSyntax;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class FileDefinitions implements Definitions {

    private static final String ITEMS_FOLDER = "items";
    private static final String EVENTS_FOLDER = "events";
    private static final String SUFFIX = ".conf";

    private record Snapshot(List<JoinItem> items, Map<ItemId, JoinItem> byId, Map<Trigger, TriggerRule> rules) {}

    private final Path dataFolder;
    private final PluginSettings settings;
    private final Styler styler;
    private static final String LOCKED = "locked";

    private final Logger logger;

    private volatile Snapshot current;

    public FileDefinitions(Path dataFolder, PluginSettings settings, Styler styler, Logger logger) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.current = read();
    }

    public void reload() {
        this.current = read();
    }

    @Override
    public List<JoinItem> items() {
        return current.items();
    }

    @Override
    public Optional<JoinItem> find(ItemId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(current.byId().get(id));
    }

    @Override
    public TriggerRule rule(Trigger trigger) {
        Objects.requireNonNull(trigger, "trigger");
        TriggerRule rule = current.rules().get(trigger);
        return rule == null ? TriggerRule.defaultFor(trigger) : rule;
    }

    private Snapshot read() {
        List<JoinItem> items = new ArrayList<>();
        Map<ItemId, JoinItem> byId = new LinkedHashMap<>();

        for (Path file : filesIn(dataFolder.resolve(ITEMS_FOLDER))) {
            readItem(file).ifPresent(item -> {
                items.add(item);
                byId.put(item.id(), item);
            });
        }

        Map<Trigger, TriggerRule> rules = new EnumMap<>(Trigger.class);
        for (Trigger trigger : Trigger.values()) {
            Path file = dataFolder.resolve(EVENTS_FOLDER).resolve(trigger.id() + SUFFIX);
            rules.put(trigger, Files.isRegularFile(file) ? readRule(trigger, file) : TriggerRule.defaultFor(trigger));
        }
        return new Snapshot(List.copyOf(items), Map.copyOf(byId), Map.copyOf(rules));
    }

    private List<Path> filesIn(Path folder) {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> found = Files.list(folder)) {
            return found.filter(path -> path.getFileName().toString().endsWith(SUFFIX))
                    .filter(Files::isRegularFile)
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            logger.warn("Cannot list {}", folder, unreadable);
            return List.of();
        }
    }

    private Optional<JoinItem> readItem(Path file) {
        String stem = stemOf(file);
        ItemId id;
        try {
            id = new ItemId(stem);
        } catch (IllegalArgumentException badName) {
            logger.warn("Skipping {}: the file name is not a usable item id ({})", file, badName.getMessage());
            return Optional.empty();
        }

        try {
            HoconConfig config = HoconConfig.load(file);
            return Optional.of(new JoinItem(
                    id,
                    new SlotIndex(config.getInt("slot", 0)),
                    readAppearance(config),
                    readTriggers(file, config),
                    readRestrictions(file, config),
                    readCooldown(file, config),
                    new RegionFilter(new LinkedHashSet<>(config.getList("regions", String.class))),
                    config.getList("skip-when", String.class),
                    readActions(file, config, "left-click"),
                    readActions(file, config, "right-click")));
        } catch (RuntimeException unusable) {
            logger.warn("Skipping the item {}: {}", file, unusable.getMessage());
            return Optional.empty();
        }
    }

    private Appearance readAppearance(HoconConfig config) {
        return new Appearance(
                config.getString("material", "STONE"),
                style(config.getString("name", "")),
                config.getList("lore", String.class).stream().map(this::style).toList(),
                config.getInt("custom-model-data", Appearance.NO_MODEL_DATA),
                config.getBoolean("glow", false),
                config.getBoolean("unbreakable", false));
    }

    private Restrictions readRestrictions(Path file, HoconConfig config) {
        for (String key : config.keys("restrictions")) {
            if (!LOCKED.equals(key)) {
                logger.warn("Ignoring the unknown restriction '{}' in {}: the only restriction is 'locked'", key, file);
            }
        }
        return new Restrictions(config.getBoolean("restrictions." + LOCKED, false));
    }

    private Set<Trigger> readTriggers(Path file, HoconConfig config) {
        Set<Trigger> triggers = new LinkedHashSet<>();
        for (String raw : config.getList("triggers", String.class)) {
            Optional<Trigger> matched = Trigger.byId(raw);
            if (matched.isEmpty()) {
                logger.warn("Ignoring the unknown trigger '{}' in {}", raw, file);
                continue;
            }
            triggers.add(matched.get());
        }
        return triggers;
    }

    private Duration readCooldown(Path file, HoconConfig config) {
        String raw = config.getString("cooldown", "");
        if (raw.isBlank()) {
            return settings.current().defaultCooldown();
        }
        Optional<Duration> parsed = Durations.tryParse(raw);
        if (parsed.isEmpty()) {
            logger.warn("The cooldown '{}' in {} is not a duration; using the default", raw, file);
            return settings.current().defaultCooldown();
        }
        return parsed.get();
    }

    private List<Action> readActions(Path file, HoconConfig config, String path) {
        List<Action> actions = new ArrayList<>();
        for (String line : config.getList(path, String.class)) {
            try {
                actions.add(styled(ActionSyntax.parse(line)));
            } catch (IllegalArgumentException unusable) {
                logger.warn("Ignoring the action '{}' under {} in {}: {}", line, path, file, unusable.getMessage());
            }
        }
        return actions;
    }

    private String style(String operatorText) {
        return styler.apply(operatorText, settings.current().language().defaultLocale());
    }

    private static final Set<String> TEXT_VERBS =
            Set.of("[message]", "[broadcast]", "[actionbar]", "[title]", "[subtitle]", "[bossbar]");

    private Action styled(Action action) {
        return switch (action) {
            case Action.Engine engine -> new Action.Engine(styledLine(engine.line()));
            case Action.SendToServer server -> server;
            case Action.OpenMenu menu -> menu;
        };
    }

    private String styledLine(String line) {
        int close = line.indexOf(']');
        if (close < 0) {
            return line;
        }
        String head = line.substring(0, close + 1).strip().toLowerCase(Locale.ROOT);
        if (!TEXT_VERBS.contains(head)) {
            return line;
        }
        return line.substring(0, close + 1) + " "
                + style(line.substring(close + 1).strip());
    }

    private TriggerRule readRule(Trigger trigger, Path file) {
        try {
            HoconConfig config = HoconConfig.load(file);
            if (!config.getBoolean("enabled", true)) {
                return TriggerRule.disabled(trigger);
            }
            return new TriggerRule(trigger, true, readDelay(file, config), readActions(file, config, "actions"));
        } catch (RuntimeException unusable) {
            logger.warn("Cannot read {}: {}; the trigger keeps its defaults", file, unusable.getMessage());
            return TriggerRule.defaultFor(trigger);
        }
    }

    private Duration readDelay(Path file, HoconConfig config) {
        String raw = config.getString("delay", "");
        if (raw.isBlank()) {
            return Duration.ZERO;
        }
        Optional<Duration> parsed = Durations.tryParse(raw);
        if (parsed.isEmpty()) {
            logger.warn("The delay '{}' in {} is not a duration; running at once", raw, file);
            return Duration.ZERO;
        }
        return parsed.get();
    }

    private static String stemOf(Path file) {
        String name = file.getFileName().toString();
        return name.substring(0, name.length() - SUFFIX.length());
    }
}
