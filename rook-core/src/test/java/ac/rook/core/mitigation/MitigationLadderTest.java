/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

import ac.rook.core.PlaySession;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.check.violation.Violations;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.entity.EntitySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.AttackSession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;

import static ac.rook.core.player.action.attack.AttackSession.SOUTH;
import static ac.rook.core.player.action.attack.AttackSession.TARGET;
import static org.assertj.core.api.Assertions.assertThat;

class MitigationLadderTest {

    private static final int HORSE = 9;
    private static final CheckInfo GRADUAL =
            MitigationTrigger.INFO.gradualMitigations().lastingMitigationsAt(5);
    private static final String LASTING_AT = "checks.trigger.lasting-mitigations-at";

    private final AttackSession session = new AttackSession(Release.V26_4);

    @Test
    void theMitigationClimbsWithTheLevelToCancellingAttacks() {
        session.addPlayer(TARGET, 2.0, 64.0, 0.0);

        for (int attack = 0; attack < 3; attack++) {
            session.attackLooking(SOUTH);
        }
        assertThat(damage()).isEqualTo(0.5);
        assertThat(attacksCancelled()).isFalse();

        for (int attack = 0; attack < 3; attack++) {
            session.attackLooking(SOUTH);
        }
        assertThat(attacksCancelled()).isTrue();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            HIT       | 2 | ATTACK_CANCELLED ATTACK_DAMAGE_SHORT
            HIT       | 3 | ATTACK_CANCELLED ATTACK_DAMAGE_SHORT_STRONG ATTACK_DAMAGE_LONG DEFENSE_LONG
            HIT       | 6 | ATTACK_CANCELLED ATTACK_DAMAGE_SHORT_STRONG ATTACK_SHORT ATTACK_DAMAGE_LONG_STRONG ATTACK_REACH_LONG DEFENSE_LONG_STRONG SHIELD_LONG
            ATTACK    | 2 | ATTACK_CANCELLED ATTACK_DAMAGE_SHORT
            ATTACK    | 3 | ATTACK_CANCELLED ATTACK_DAMAGE_SHORT_STRONG
            ATTACK    | 5 | ATTACK_CANCELLED ATTACK_DAMAGE_SHORT_STRONG
            ATTACK    | 6 | ATTACK_CANCELLED ATTACK_DAMAGE_SHORT_STRONG ATTACK_SHORT
            COMBAT    | 3 | ATTACK_DAMAGE_LONG
            INTERACT  | 2 | INTERACT_SHORT
            INTERACT  | 3 | INTERACT_LONG
            ITEM_USE  | 2 | ITEM_USE_SHORT
            ITEM_USE  | 3 | ITEM_USE_LONG
            SLOT      | 2 | SLOT_SHORT
            SLOT      | 3 | SLOT_LONG
            SPRINT    | 2 | SPRINT_CANCELLED
            SPRINT    | 3 | SPRINT_SHORT
            INVENTORY | 2 | INVENTORY_CLICK_SHORT
            INVENTORY | 3 | INVENTORY_CLICK_LONG
            BREAK     | 2 | BLOCK_BREAK_SHORT
            BREAK     | 3 | BLOCK_BREAK_LONG
            PLACE     | 2 | BLOCK_PLACE_SHORT
            PLACE     | 3 | BLOCK_PLACE_LONG
            GLIDE     | 2 | GLIDE_SHORT
            GLIDE     | 3 | GLIDE_LONG
            MOVEMENT  | 6 | MOVE_CANCELLED SETBACK
            GROUND    | 2 | GROUND_CLEARED SETBACK ITEM_USE_SHORT BLOCK_PLACE_SHORT BLOCK_BREAK_SHORT
            GROUND    | 5 | GROUND_CLEARED SETBACK ITEM_USE_LONG BLOCK_PLACE_LONG BLOCK_BREAK_LONG REGENERATION_SHORT
            GROUND    | 6 | GROUND_CLEARED SETBACK ITEM_USE_LONG BLOCK_PLACE_LONG BLOCK_BREAK_LONG REGENERATION_LONG
            TICK      | 2 | SETBACK TICK_SHORT ITEM_USE_SHORT
            TICK      | 5 | SETBACK TICK_LONG ITEM_USE_LONG REGENERATION_SHORT ATTACK_DAMAGE_SHORT
            TICK      | 6 | SETBACK TICK_LONG ITEM_USE_LONG REGENERATION_LONG ATTACK_DAMAGE_SHORT_STRONG
            SETBACK   | 6 | SETBACK
            PACKET    | 6 | PACKET_CANCELLED
            """)
    void startsTheMitigationsOfTheLevel(MitigationLadder ladder, int level, String mitigations) {
        assertThat(climbed(ladder, level, false)).containsExactly(mitigations.split(" "));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            ATTACK    | 4  | ATTACK_CANCELLED
            ATTACK    | 5  | ATTACK_CANCELLED ATTACK_DAMAGE_HALVED
            ATTACK    | 9  | ATTACK_CANCELLED ATTACK_DAMAGE_HALVED
            ATTACK    | 10 | ATTACK_CANCELLED ATTACK_DAMAGE_HALVED_LONG
            COMBAT    | 5  | ATTACK_DAMAGE_LONG
            COMBAT    | 10 | ATTACK_DAMAGE_LONG
            INTERACT  | 4  | INTERACT_SHORT
            INTERACT  | 5  | INTERACT_LONG
            INTERACT  | 10 | INTERACT_LONGEST
            ITEM_USE  | 4  | ITEM_USE_SHORT
            ITEM_USE  | 5  | ITEM_USE_LONG
            ITEM_USE  | 10 | ITEM_USE_LONGEST
            SLOT      | 4  | SLOT_SHORT
            SLOT      | 5  | SLOT_LONG
            SLOT      | 10 | SLOT_LONGEST
            SPRINT    | 4  | SPRINT_CANCELLED
            SPRINT    | 5  | SPRINT_SHORT
            SPRINT    | 10 | SPRINT_LONG
            INVENTORY | 4  | INVENTORY_CLICK_SHORT
            INVENTORY | 5  | INVENTORY_CLICK_LONGER
            INVENTORY | 10 | INVENTORY_CLICK_LONGEST
            BREAK     | 4  | BLOCK_BREAK_SHORT
            BREAK     | 5  | BLOCK_BREAK_LONG
            BREAK     | 10 | BLOCK_BREAK_LONGEST
            PLACE     | 4  | BLOCK_PLACE_SHORT
            PLACE     | 5  | BLOCK_PLACE_LONG
            PLACE     | 10 | BLOCK_PLACE_LONGEST
            GLIDE     | 4  | GLIDE_SHORT
            GLIDE     | 5  | GLIDE_LONG
            GLIDE     | 10 | GLIDE_LONGEST
            MOVEMENT  | 10 | MOVE_CANCELLED SETBACK
            GROUND    | 4  | GROUND_CLEARED SETBACK ITEM_USE_SHORT BLOCK_PLACE_SHORT BLOCK_BREAK_SHORT
            GROUND    | 5  | GROUND_CLEARED SETBACK ITEM_USE_LONG BLOCK_PLACE_LONG BLOCK_BREAK_LONG REGENERATION_SHORT
            GROUND    | 10 | GROUND_CLEARED SETBACK ITEM_USE_LONGEST BLOCK_PLACE_LONGEST BLOCK_BREAK_LONGEST REGENERATION_LONG
            """)
    void aGradualCheckOnlyCancelsBelowItsLastingLevel(MitigationLadder ladder, int level, String mitigations) {
        assertThat(climbed(GRADUAL, ladder, level, false)).containsExactly(mitigations.split(" "));
    }

    @ParameterizedTest
    @EnumSource
    void aGradualCheckThatNeverLastsStartsNoLastingMitigation(MitigationLadder ladder) {
        assertThat(climbed(GRADUAL.withoutLastingMitigations(), ladder, 100, true))
                .noneMatch(mitigation -> Mitigation.valueOf(mitigation).lasting());
    }

    @Test
    void aFewFlagsOfACheckABadConnectionCanTriggerCostNothing() {
        assertThat(climbed(GRADUAL, MitigationLadder.COMBAT, 4, false)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"4, BLOCK_PLACE_SHORT", "7, BLOCK_PLACE_LONG", "14, BLOCK_PLACE_LONGEST"})
    void theLastingLevelOfTheConfigWins(int level, String mitigation) {
        assertThat(climbed(GRADUAL, MitigationLadder.PLACE, level, false, Map.of(LASTING_AT, "7")))
                .containsExactly(mitigation);
    }

    @ParameterizedTest
    @CsvSource({"checks.trigger.lasting-mitigations-at, 0", "checks.trigger.lasting-mitigations, false"})
    void aCheckWhoseMitigationsMayNotLastOnlyCancels(String key, String value) {
        assertThat(climbed(MitigationTrigger.INFO, MitigationLadder.HIT, 100, false, Map.of(key, value)))
                .allMatch(mitigation -> !Mitigation.valueOf(mitigation).lasting())
                .contains("ATTACK_CANCELLED");
    }

    @Test
    void aCheckWithMitigateOffClimbsNoLadder() {
        assertThat(climbed(GRADUAL, MitigationLadder.PLACE, 10, false, Map.of("checks.trigger.mitigate", "false")))
                .isEmpty();
    }

    @ParameterizedTest
    @EnumSource
    void aFlagThatDidNotCountStartsNothing(MitigationLadder ladder) {
        assertThat(climbed(ladder, Violations.NOT_FLAGGED, false)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"2, SETBACK", "3, SETBACK RIDE_SHORT", "5, SETBACK RIDE_SHORT", "6, SETBACK RIDE_LONG"})
    void aRiderWhoKeepsFlaggingGetsOff(int level, String mitigations) {
        assertThat(climbed(MitigationLadder.SETBACK, level, true)).containsExactly(mitigations.split(" "));
    }

    @ParameterizedTest
    @CsvSource({"5, 2, SETBACK", "5, 3, SETBACK RIDE_SHORT", "5, 6, SETBACK RIDE_LONG"})
    void aRiderGetsOffAtTheSameLevelWhateverTheLastingLevel(int lastingLevel, int level, String mitigations) {
        assertThat(climbed(
                        MitigationTrigger.INFO.lastingMitigationsAt(lastingLevel),
                        MitigationLadder.SETBACK,
                        level,
                        true))
                .containsExactly(mitigations.split(" "));
    }

    @Test
    void aRiderWhoseLastingMitigationsAreOffOnlyGetsOff() {
        assertThat(climbed(MitigationTrigger.INFO.withoutLastingMitigations(), MitigationLadder.SETBACK, 3, true))
                .containsExactly("SETBACK", "RIDE_CANCELLED");
    }

    @Test
    void aPacketHasTheLadderOfWhatItDoes() {
        assertThat(ladder(PlayerAction.Action.STAB)).isEqualTo(MitigationLadder.ATTACK);
        assertThat(ladder(PlayerAction.Action.RELEASE_USE_ITEM)).isEqualTo(MitigationLadder.ITEM_USE);
        assertThat(ladder(PlayerAction.Action.DROP_ITEM)).isEqualTo(MitigationLadder.INVENTORY);
        assertThat(ladder(PlayerAction.Action.DROP_ALL_ITEMS)).isEqualTo(MitigationLadder.INVENTORY);
        assertThat(ladder(PlayerAction.Action.SWAP_ITEM_WITH_OFFHAND)).isEqualTo(MitigationLadder.INVENTORY);
        assertThat(ladder(PlayerAction.Action.START_DESTROY_BLOCK)).isEqualTo(MitigationLadder.BREAK);
        assertThat(ladder(PlayerAction.Action.STOP_DESTROY_BLOCK)).isEqualTo(MitigationLadder.BREAK);
        assertThat(ladder(PlayerCommand.Action.START_SPRINTING)).isEqualTo(MitigationLadder.SPRINT);
        assertThat(ladder(PlayerCommand.Action.STOP_SPRINTING)).isEqualTo(MitigationLadder.SPRINT);
        assertThat(ladder(PlayerCommand.Action.OPEN_INVENTORY)).isEqualTo(MitigationLadder.INVENTORY);
        assertThat(ladder(PlayerCommand.Action.STOP_SLEEPING)).isEqualTo(MitigationLadder.NONE);
    }

    private MitigationLadder ladder(PlayerAction.Action action) {
        return MitigationLadder.of(
                session.session().packet(Play.Serverbound.PLAYER_ACTION, packet -> packet.action(action)));
    }

    private MitigationLadder ladder(PlayerCommand.Action action) {
        return MitigationLadder.of(
                session.session().packet(Play.Serverbound.PLAYER_COMMAND, packet -> packet.action(action)));
    }

    // the names of the mitigations a check starts that climbs the ladder at this level
    private static List<String> climbed(MitigationLadder ladder, int level, boolean rides) {
        return climbed(MitigationTrigger.INFO, ladder, level, rides);
    }

    private static List<String> climbed(CheckInfo info, MitigationLadder ladder, int level, boolean rides) {
        return climbed(info, ladder, level, rides, Map.of());
    }

    private static List<String> climbed(
            CheckInfo info, MitigationLadder ladder, int level, boolean rides, Map<String, String> settings) {
        MitigationTrigger trigger = new MitigationTrigger();
        CheckRegistry registry = new CheckRegistry(List.of(
                new RegisteredCheck(info, () -> (TickEndCheck) player -> ladder.climb(player, level))));
        ConfigHolder config = new ConfigHolder(RookConfig.of(registry, settings));
        PlaySession play =
                new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), trigger, trigger, true);
        if (rides) {
            EntitySession entities = new EntitySession(new WorldSession(play), null);
            entities.world().receive(entities.add(HORSE, EntityType.HORSE, 0.5, 64.0, 0.5));
            entities.world()
                    .receive(entities.passengers(HORSE, play.player().user().entityId()));
        }

        play.tickEnd();

        return trigger.calls().stream()
                .filter(call -> call.startsWith("event "))
                .map(call -> call.substring("event ".length()))
                .toList();
    }

    private double damage() {
        RookPlayer player = session.player();
        return player.mitigations()
                .strength(MitigationType.ATTACK_DAMAGE, player.checks().nanos());
    }

    private boolean attacksCancelled() {
        RookPlayer player = session.player();
        return player.mitigations().active(MitigationType.ATTACK);
    }
}
