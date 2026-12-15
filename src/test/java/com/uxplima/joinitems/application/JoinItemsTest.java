package com.uxplima.joinitems.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.joinitems.application.port.Definitions;
import com.uxplima.joinitems.application.port.PlayerItems;
import com.uxplima.joinitems.domain.Appearance;
import com.uxplima.joinitems.domain.Interaction;
import com.uxplima.joinitems.domain.ItemId;
import com.uxplima.joinitems.domain.JoinItem;
import com.uxplima.joinitems.domain.RegionFilter;
import com.uxplima.joinitems.domain.Restrictions;
import com.uxplima.joinitems.domain.SlotIndex;
import com.uxplima.joinitems.domain.Trigger;
import com.uxplima.joinitems.domain.TriggerRule;
import com.uxplima.joinitems.domain.action.Action;
import com.uxplima.uxmlib.common.KeyedCooldowns;
import org.junit.jupiter.api.Test;

class JoinItemsTest {

    private static final Action OPEN_MENU = new Action.OpenMenu("menu");

    private final UUID alex = UUID.randomUUID();
    private final List<JoinItem> items = new ArrayList<>();
    private final Map<Trigger, TriggerRule> rules = new EnumMap<>(Trigger.class);
    private final Map<UUID, Map<Integer, ItemId>> inventories = new HashMap<>();
    private final Set<String> regionsHere = new HashSet<>();
    private final Map<String, String> filled = new HashMap<>();
    private final List<Action> ran = new ArrayList<>();
    private final AtomicLong millis = new AtomicLong();
    private boolean online = true;

    private final Definitions definitions = new Definitions() {
        @Override
        public List<JoinItem> items() {
            return List.copyOf(items);
        }

        @Override
        public Optional<JoinItem> find(ItemId id) {
            return items.stream().filter(item -> item.id().equals(id)).findFirst();
        }

        @Override
        public TriggerRule rule(Trigger trigger) {
            return rules.getOrDefault(trigger, TriggerRule.defaultFor(trigger));
        }
    };
    private final PlayerItems players = new PlayerItems() {
        @Override
        public boolean isOnline(UUID player) {
            return online;
        }

        @Override
        public Optional<SlotIndex> place(UUID player, JoinItem item) {
            Map<Integer, ItemId> slots = inventories.computeIfAbsent(player, ignored -> new HashMap<>());
            if (slots.containsKey(item.slot().index())) {
                return Optional.empty();
            }
            slots.put(item.slot().index(), item.id());
            return Optional.of(item.slot());
        }

        @Override
        public int clear(UUID player) {
            Map<Integer, ItemId> slots = inventories.remove(player);
            return slots == null ? 0 : slots.size();
        }
    };

    private JoinItem item(String id, int slot, Set<Trigger> triggers, RegionFilter regions, List<String> skipWhen) {
        JoinItem item = new JoinItem(
                new ItemId(id),
                new SlotIndex(slot),
                new Appearance("COMPASS", id, List.of(), Appearance.NO_MODEL_DATA, false, false),
                triggers,
                Restrictions.NONE,
                Duration.ofSeconds(2),
                regions,
                skipWhen,
                List.of(),
                List.of(OPEN_MENU));
        items.add(item);
        return item;
    }

    private JoinItem item(String id, int slot) {
        return item(id, slot, Set.of(Trigger.JOIN), RegionFilter.ANYWHERE, List.of());
    }

    private GiveItems give() {
        GiveItem one = new GiveItem(
                definitions,
                players,
                player -> Set.copyOf(regionsHere),
                (player, text) -> Optional.ofNullable(filled.get(text)));
        return new GiveItems(definitions, one, (player, action) -> ran.add(action));
    }

    @Test
    void aJoinGivesTheItemsThatAnswerIt() {
        item("compass", 0);
        item("respawn-only", 1, Set.of(Trigger.RESPAWN), RegionFilter.ANYWHERE, List.of());

        GiveItems.Outcome outcome = give().run(alex, Trigger.JOIN);

        assertThat(outcome.given()).containsExactly(new ItemId("compass"));
        assertThat(inventories.get(alex)).containsOnlyKeys(0);
    }

    @Test
    void aTriggerThatIsSwitchedOffGivesNothing() {
        item("compass", 0);
        rules.put(Trigger.JOIN, TriggerRule.disabled(Trigger.JOIN));

        GiveItems.Outcome outcome = give().run(alex, Trigger.JOIN);

        assertThat(outcome.triggerWasEnabled()).isFalse();
        assertThat(inventories).isEmpty();
    }

    @Test
    void theTriggerRunsItsOwnActionsAfterTheItems() {
        item("compass", 0);
        Action welcome = new Action.Engine("[message] hi");
        rules.put(Trigger.JOIN, new TriggerRule(Trigger.JOIN, true, Duration.ZERO, List.of(welcome)));

        give().run(alex, Trigger.JOIN);

        assertThat(ran).containsExactly(welcome);
    }

    @Test
    void anItemOutsideItsRegionsIsNotGivenAndRegionsIgnoreCase() {
        item("spawn-only", 0, Set.of(Trigger.JOIN), new RegionFilter(Set.of(" Spawn ")), List.of());

        assertThat(give().run(alex, Trigger.JOIN).refused()).containsExactly(new ItemId("spawn-only"));
        regionsHere.add("SPAWN");
        assertThat(give().run(alex, Trigger.JOIN).given()).containsExactly(new ItemId("spawn-only"));
    }

    @Test
    void aGuardThatAnswersSomethingKeepsTheItemBack() {
        item("selector", 0, Set.of(Trigger.JOIN), RegionFilter.ANYWHERE, List.of("%game_in_round%"));
        filled.put("%game_in_round%", "true");

        assertThat(give().run(alex, Trigger.JOIN).refused()).containsExactly(new ItemId("selector"));

        filled.put("%game_in_round%", "false");
        assertThat(give().run(alex, Trigger.JOIN).given()).containsExactly(new ItemId("selector"));
    }

    @Test
    void aGuardNobodyFillsIsPassedOver() {
        assertThat(JoinItem.stops("%nobody%", "%nobody%")).isFalse();
        assertThat(JoinItem.stops("%x%", " no ")).isFalse();
        assertThat(JoinItem.stops("%x%", "arena-2")).isTrue();
    }

    @Test
    void aTakenSlotOrAnOfflinePlayerIsRefused() {
        item("compass", 0);
        item("clock", 0);

        assertThat(give().run(alex, Trigger.JOIN).refused()).containsExactly(new ItemId("clock"));
        online = false;
        assertThat(new ClearItems(players).run(alex)).isZero();
    }

    @Test
    void aClickRunsTheBoundActionsOnceInsideItsCooldown() {
        item("compass", 0);
        ClickItem click =
                new ClickItem(definitions, KeyedCooldowns.withClock(millis::get), (player, action) -> ran.add(action));

        assertThat(click.run(alex, new ItemId("compass"), Interaction.RIGHT))
                .isEqualTo(new ClickItem.Outcome.Ran(new ItemId("compass"), 1));
        assertThat(click.run(alex, new ItemId("compass"), Interaction.RIGHT))
                .isInstanceOf(ClickItem.Outcome.OnCooldown.class);
        millis.addAndGet(2000);
        assertThat(click.run(alex, new ItemId("compass"), Interaction.RIGHT)).isInstanceOf(ClickItem.Outcome.Ran.class);
        assertThat(ran).containsExactly(OPEN_MENU, OPEN_MENU);
    }

    @Test
    void aSideWithNothingBoundDoesNothing() {
        item("compass", 0);
        ClickItem click =
                new ClickItem(definitions, KeyedCooldowns.withClock(millis::get), (player, action) -> ran.add(action));

        assertThat(click.run(alex, new ItemId("compass"), Interaction.LEFT))
                .isEqualTo(new ClickItem.Outcome.NothingBound(new ItemId("compass")));
        assertThat(click.run(alex, new ItemId("gone"), Interaction.LEFT))
                .isEqualTo(new ClickItem.Outcome.NoSuchItem(new ItemId("gone")));
    }

    @Test
    void anIdIsLowerCaseLettersDigitsAndDashes() {
        assertThat(new ItemId("Server-Selector").value()).isEqualTo("server-selector");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new ItemId("no spaces"))
                .isInstanceOf(IllegalArgumentException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new SlotIndex(41))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
