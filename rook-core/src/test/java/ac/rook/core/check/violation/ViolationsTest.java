/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation;

import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.config.mod.ModAction;
import ac.rook.core.config.section.MemorySection;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ViolationsTest {

    private static final long SECOND = 1_000_000_000L;
    private static final long MINUTE = 60 * SECOND;

    private final ViolationLog log = new ViolationLog();

    @Test
    void alertsAndPunishesAtAtAndEachEveryAfterAndOnceWhereEveryIsZero() {
        PlaySession session = session(
                ViolationLog.EVERY_TICK,
                Map.of(
                        "checks.punish", "true",
                        "commands.kick", "kick %rk_player%",
                        "checks.every-tick.alert.at", "2",
                        "checks.every-tick.alert.every", "3",
                        "checks.every-tick.punish.1.at", "3",
                        "checks.every-tick.punish.1.run", "kick",
                        "checks.every-tick.punish.2.at", "100",
                        "checks.every-tick.punish.2.run", "kick"));
        for (int tick = 0; tick < 8; tick++) {
            session.tickEnd();
        }

        assertThat(log.lines())
                .filteredOn(line -> !line.startsWith("flag"))
                .containsExactly("alert 2", "punish 3 kick %rk_player%", "alert 5", "alert 8");
        assertThat(log.lines()).filteredOn(line -> line.startsWith("flag")).hasSize(8);
    }

    @Test
    void alertsAtEveryLevelAndPunishesNeverByDefault() {
        PlaySession session = session(ViolationLog.EVERY_TICK, Map.of());
        session.tickEnd();
        session.tickEnd();

        assertThat(log.lines())
                .containsExactly("flag Every Tick 1 tick 1", "alert 1", "flag Every Tick 2 tick 2", "alert 2");
    }

    @Test
    void aLevelFallsByOneEachPeriodAndAFlagDoesNotRestartIt() {
        PlaySession session = session(ViolationLog.EVERY_TICK.decayMinutes(1), Map.of());
        for (int tick = 0; tick < 3; tick++) {
            session.tickEnd();
        }
        Violations violations = session.player().violations();

        assertThat(violations.level(0, MINUTE - 1)).isEqualTo(3);
        assertThat(violations.level(0, 2 * MINUTE)).isEqualTo(1);
        assertThat(violations.level(0, 9 * MINUTE)).isZero();

        session.advanceTo(MINUTE + MINUTE / 2);
        session.tickEnd();
        assertThat(violations.level(0, 2 * MINUTE - 1)).isEqualTo(3);
        assertThat(violations.level(0, 2 * MINUTE)).isEqualTo(2);
    }

    @Test
    void eachStepRunsAtItsLevelAndTheLastClearsEveryLevel() {
        PlaySession session = session(
                ViolationLog.EVERY_TICK,
                Map.of(
                        "checks.punish", "true",
                        "commands.warn", "warn %rk_player%",
                        "commands.kick", "kick %rk_player%",
                        "checks.every-tick.punish.1.at", "1",
                        "checks.every-tick.punish.1.run", "warn",
                        "checks.every-tick.punish.2.at", "3",
                        "checks.every-tick.punish.2.run", "kick"));
        for (int tick = 0; tick < 4; tick++) {
            session.tickEnd();
        }

        assertThat(log.lines())
                .filteredOn(line -> line.startsWith("punish"))
                .containsExactly("punish 1 warn %rk_player%", "punish 3 kick %rk_player%", "punish 1 warn %rk_player%");
        assertThat(session.player().violations().level(0, 0)).isEqualTo(1);
    }

    @Test
    void theLastPunishmentClearsTheLevelsWhateverItDoesAndInAnyOrder() {
        PlaySession session = session(
                ViolationLog.EVERY_TICK,
                Map.of(
                        "checks.punish", "true",
                        "commands.kick", "kick %rk_player%",
                        "commands.notify", "notify %rk_player%",
                        "checks.every-tick.punish.1.at", "3",
                        "checks.every-tick.punish.1.run", "notify",
                        "checks.every-tick.punish.2.at", "2",
                        "checks.every-tick.punish.2.run", "kick"));
        for (int tick = 0; tick < 5; tick++) {
            session.tickEnd();
        }

        assertThat(log.lines())
                .filteredOn(line -> line.startsWith("punish"))
                .containsExactly(
                        "punish 2 kick %rk_player%", "punish 3 notify %rk_player%", "punish 2 kick %rk_player%");
    }

    @Test
    void aFamilyAlertsAtTheLevelOfItsTypesTogetherWithWhatEachFlaggedAndATypeWithItsOwnApart() {
        List<CheckInfo> types = List.of(
                type("First").alertAt(4, 4).alertAsFamily(),
                type("Second").alertAt(4, 4).alertAsFamily(),
                type("Own").alertAt(2, 2));
        CheckRegistry registry =
                new CheckRegistry(List.of(new RegisteredCheck(types, () -> new EachTypeInTurn(types))));

        assertThat(alerts(registry, Map.of()))
                .containsExactly("alert 4 First ×2, Second ×2", "alert 2", "alert 8 First ×2, Second ×2", "alert 4");
        assertThat(alerts(
                        registry,
                        Map.of(
                                "checks.in-turn.alert.at",
                                "6",
                                "checks.in-turn.alert.every",
                                "0",
                                "checks.in-turn.alert.apart",
                                "false")))
                .containsExactly("alert 6 First ×2, Second ×2, Own ×2");
        assertThat(alerts(registry, Map.of("checks.in-turn.alert.at", "0", "checks.in-turn.types.own.alert.at", "3")))
                .containsExactly("alert 3");
        assertThat(alerts(registry, Map.of("checks.in-turn.types.second.alert.at", "0")))
                .containsExactly("alert 2", "alert 4 First ×4", "alert 4");
    }

    private List<String> alerts(CheckRegistry registry, Map<String, String> settings) {
        log.lines().clear();
        PlaySession session =
                new PlaySession(Release.V26_4, registry, new ConfigHolder(RookConfig.of(registry, settings)), log);
        for (int tick = 0; tick < 12; tick++) {
            session.tickEnd();
        }
        return log.lines().stream().filter(line -> line.startsWith("alert")).toList();
    }

    @Test
    void aFamilysPunishmentCountsItsTypesTogetherAndATypeWithItsOwnApart() {
        List<CheckInfo> types =
                List.of(type("First").withFamily(), type("Second").withFamily(), type("Own"));
        CheckRegistry registry =
                new CheckRegistry(List.of(new RegisteredCheck(types, () -> new EachTypeInTurn(types))));
        RookConfig config = RookConfig.read(
                new MemorySection(Map.of("checks.punish", "true")),
                new MemorySection(Map.of(
                        "commands.kick", "kick %rk_player%",
                        "checks.in-turn.punish.1.at", "3",
                        "checks.in-turn.punish.1.run", "kick",
                        "checks.in-turn.punish.2.at", "100",
                        "checks.in-turn.punish.2.run", "kick",
                        "checks.in-turn.types.own.punish.1.at", "2",
                        "checks.in-turn.types.own.punish.1.run", "kick",
                        "checks.in-turn.types.own.punish.2.at", "100",
                        "checks.in-turn.types.own.punish.2.run", "kick")),
                new MemorySection(Map.of()),
                new MemorySection(Map.of()),
                registry);
        PlaySession session = new PlaySession(Release.V26_4, registry, new ConfigHolder(config), log);
        for (int tick = 0; tick < 6; tick++) {
            session.tickEnd();
        }

        assertThat(log.lines())
                .filteredOn(line -> !line.startsWith("alert"))
                .containsExactly(
                        "flag In Turn (First) 1 ",
                        "flag In Turn (Second) 1 ",
                        "flag In Turn (Own) 1 ",
                        "flag In Turn (First) 2 ",
                        "punish 2 kick %rk_player%",
                        "flag In Turn (Second) 2 ",
                        "flag In Turn (Own) 2 ",
                        "punish 2 kick %rk_player%");
    }

    @Test
    void aTypeWithAPaceOfItsOwnAlertsAtItAndLeavesItsFamilyAtEveryFlag() {
        List<CheckInfo> types =
                List.of(type("First").alertAt(1, 10), type("Second").alertAt(3, 10), type("Own"));
        CheckRegistry registry =
                new CheckRegistry(List.of(new RegisteredCheck(types, () -> new EachTypeInTurn(types))));

        assertThat(alerts(registry, Map.of()))
                .containsExactly("alert 1", "alert 1", "alert 2", "alert 3", "alert 3", "alert 4");
    }

    @Test
    void aPunishmentBelowTheLevelAlertsStartAtComesWithAnAlertUnlessTheyAreOff() {
        Map<String, String> settings = Map.of(
                "checks.punish", "true",
                "commands.kick", "kick %rk_player%",
                "checks.every-tick.punish.at", "2",
                "checks.every-tick.punish.run", "kick");
        PlaySession session = session(ViolationLog.EVERY_TICK.alertAt(50, 50), settings);
        session.tickEnd();
        session.tickEnd();
        assertThat(log.lines())
                .filteredOn(line -> !line.startsWith("flag"))
                .containsExactly("alert 2", "punish 2 kick %rk_player%");

        log.lines().clear();
        PlaySession silent = session(ViolationLog.EVERY_TICK.alertAt(0, 0), settings);
        silent.tickEnd();
        silent.tickEnd();
        assertThat(log.lines())
                .filteredOn(line -> !line.startsWith("flag"))
                .containsExactly("punish 2 kick %rk_player%");
    }

    @Test
    void aFlagAnotherPluginCancelsCountsForNothing() {
        log.cancels();
        PlaySession session = session(ViolationLog.EVERY_TICK, Map.of());
        session.tickEnd();

        assertThat(log.calls()).isEqualTo(1);
        assertThat(log.lines()).isEmpty();
        assertThat(session.player().violations().level(0, 0)).isZero();
    }

    @Test
    void anExemptionLeavesOutWhatItNamesForAsLongAsItLasts() {
        PlaySession session = session(ViolationLog.EVERY_TICK, Map.of());
        exempt(session, Exempt.ALERT, ExemptionScope.EVERY_CHECK);
        session.tickEnd();
        exempt(session, Exempt.CHECK, ExemptionScope.of(CheckCategory.PACKET));
        session.tickEnd();
        exempt(session, Exempt.CHECK, ExemptionScope.of("another"));
        session.advanceTo(2 * SECOND);
        session.tickEnd();

        assertThat(log.lines()).containsExactly("flag Every Tick 1 tick 1", "flag Every Tick 2 tick 3", "alert 2");
    }

    @Test
    void anExemptionFromPunishmentsRunsNoCommandAndDisconnectsNobody() {
        PlaySession session = session(ViolationLog.EVERY_TICK, punishedAtOnce("true"));
        exempt(session, Exempt.PUNISHMENT, ExemptionScope.EVERY_CHECK);
        for (int tick = 0; tick < 5; tick++) {
            session.tickEnd();
        }
        disconnect(session);

        assertThat(log.lines()).filteredOn(line -> line.startsWith("alert")).hasSize(5);
        assertThat(log.lines()).noneMatch(ViolationsTest::punishes);
        assertThat(session.closed()).isNull();

        session.advanceTo(2 * SECOND);
        disconnect(session);
        session.tickEnd();
        assertThat(log.lines())
                .filteredOn(ViolationsTest::punishes)
                .containsExactly("disconnect Listed", "punish 6 kick %rk_player%");
        assertThat(session.closed()).isEqualTo("Rook: disconnect.exceeded_packet_rate");
    }

    @Test
    void withPunishmentsOffNoCommandRunsAndNoModDisconnects() {
        PlaySession session = session(ViolationLog.EVERY_TICK, punishedAtOnce("false"));
        session.tickEnd();
        disconnect(session);

        assertThat(log.lines()).containsExactly("flag Every Tick 1 tick 1", "alert 1");
    }

    private static Map<String, String> punishedAtOnce(String punish) {
        return Map.of(
                "commands.kick", "kick %rk_player%",
                "checks.punish", punish,
                "checks.max-flags", "3",
                "checks.every-tick.punish.at", "1",
                "checks.every-tick.punish.every", "1",
                "checks.every-tick.punish.run", "kick");
    }

    private static boolean punishes(String line) {
        return line.startsWith("punish") || line.startsWith("disconnect");
    }

    private static void disconnect(PlaySession session) {
        ListedMod mod = new ListedMod("Listed", ModAction.DISCONNECT, List.of(), List.of(), List.of());
        session.onPlayerThread(
                player -> player.violations().disconnect(ViolationLog.EVERY_TICK, mod, 1, session.nanos()));
    }

    private static void exempt(PlaySession session, Exempt from, ExemptionScope scope) {
        session.player()
                .exemptions()
                .start(new Exemption(() -> "Test", "", Duration.ofSeconds(1), scope, Set.of(from)), 0);
    }

    private static CheckInfo type(String type) {
        return CheckInfo.of(CheckCategory.PACKET, "In Turn", type, "Flags its types in turn");
    }

    @Test
    void disconnectsPastTheFlagLimitOfTenSecondsAndNotBefore() {
        PlaySession session = session(ViolationLog.EVERY_TICK, Map.of("checks.max-flags", "3"));
        for (int tick = 0; tick < 3; tick++) {
            session.tickEnd();
        }
        session.advanceTo(11 * SECOND);
        for (int tick = 0; tick < 3; tick++) {
            session.tickEnd();
        }
        assertThat(session.closed()).isNull();

        session.tickEnd();
        assertThat(session.closed()).isEqualTo("Rook: disconnect.exceeded_packet_rate");
    }

    @Test
    void aFlagLimitOfZeroDisconnectsNobody() {
        PlaySession session = session(ViolationLog.EVERY_TICK, Map.of("checks.max-flags", "0"));
        for (int tick = 0; tick < 400; tick++) {
            session.tickEnd();
        }
        assertThat(session.closed()).isNull();
    }

    private PlaySession session(CheckInfo info, Map<String, String> settings) {
        CheckRegistry registry = log.registry(info);
        RookConfig config = RookConfig.of(registry, settings);
        return new PlaySession(Release.V26_4, registry, new ConfigHolder(config), log);
    }

    private static final class EachTypeInTurn implements TickEndCheck {

        private final List<CheckInfo> types;
        private int flagged;

        private EachTypeInTurn(List<CheckInfo> types) {
            this.types = types;
        }

        @Override
        public void tickEnd(RookPlayer player) {
            flag(player, types.get(flagged++ % types.size()), "");
        }
    }
}
