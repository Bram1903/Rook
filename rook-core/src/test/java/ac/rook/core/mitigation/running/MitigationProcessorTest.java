/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.running;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationTrigger;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.request.Ending;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MitigationProcessorTest {

    private static final long MILLISECOND = 1_000_000L;

    private final MitigationTrigger trigger = new MitigationTrigger();
    private final CheckRegistry registry = trigger.registry();
    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
    private final PlaySession session =
            new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), trigger, trigger, true);
    private final LabelledClient client = new LabelledClient(session);
    private final MitigationProcessor mitigations = session.player().mitigations();

    @Test
    void theStrongestActiveOfATypeWinsAndAWeakerOneOutlastingItIsAppliedAfter() {
        assertThat(damage(0)).isEqualTo(1.0);
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);
        assertThat(damage(400)).isEqualTo(0.75);
        mitigateAt(500, Mitigation.ATTACK_DAMAGE_SHORT_STRONG);
        mitigateAt(900, Mitigation.ATTACK_DAMAGE_SHORT);

        assertThat(damage(900)).isEqualTo(0.5);
        assertThat(damage(1_400)).isEqualTo(0.5);
        assertThat(damage(1_600)).isEqualTo(0.75);
        assertThat(damage(2_000)).isEqualTo(1.0);
    }

    @Test
    void mitigatingAgainOnlyMakesItLastLonger() {
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);
        mitigateAt(800, Mitigation.ATTACK_DAMAGE_SHORT);

        assertThat(damage(900)).isEqualTo(0.75);
        assertThat(damage(1_700)).isEqualTo(0.75);
        assertThat(damage(1_800)).isEqualTo(1.0);
        assertThat(mitigations.active(MitigationType.ATTACK, 900 * MILLISECOND)).isFalse();
    }

    @Test
    void aMitigationCountsAtTheServerForWhatCameInBeforeItsEnd() {
        serverTickAt(0);
        mitigateAt(10, Mitigation.INVENTORY_CLICK_SHORT);
        serverTickAt(50);
        assertThat(atServer(60)).isTrue();
        serverTickAt(100);
        assertThat(atServer(110)).isTrue();
        serverTickAt(150);
        assertThat(atServer(160)).isFalse();
        assertThat(atServer(500)).isFalse();
    }

    @Test
    void aServerThatStoodStillFindsTheMitigationInItsNextTick() {
        serverTickAt(0);
        mitigateAt(10, Mitigation.INVENTORY_CLICK_SHORT);
        serverTickAt(2_000);
        assertThat(atServer(2_010)).isTrue();
        serverTickAt(2_050);
        assertThat(atServer(2_060)).isFalse();
    }

    @Test
    void aCheckWithMitigateOffStartsNoMitigation() {
        config.swap(RookConfig.of(registry, Map.of("checks.packet.mitigate", "false")));
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);

        assertThat(damage(10)).isEqualTo(1.0);
        assertThat(trigger.calls()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"checks.lasting-mitigations", "checks.packet.lasting-mitigations"})
    void withoutLastingMitigationsOnlyTheFlaggedActionIsCancelled(String setting) {
        config.swap(RookConfig.of(registry, Map.of(setting, "false")));
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_LONG_STRONG);
        mitigateAt(0, Mitigation.BLOCK_BREAK_LONG);
        mitigateAt(0, Mitigation.SPRINT_LONG);

        assertThat(damage(10)).isEqualTo(1.0);
        assertThat(mitigations.active(MitigationType.BLOCK_BREAK, 190 * MILLISECOND))
                .isTrue();
        assertThat(mitigations.active(MitigationType.BLOCK_BREAK, 210 * MILLISECOND))
                .isFalse();
        assertThat(mitigations.activeAtServer(MitigationType.SPRINT, 190 * MILLISECOND))
                .isTrue();
        assertThat(mitigations.activeAtServer(MitigationType.SPRINT, 210 * MILLISECOND))
                .isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"mitigate", "trigger.mitigate", "trigger.enabled"})
    void turningMitigationsOffEndsTheLongOnesThatRunToo(String key) {
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_LONG_STRONG);
        assertThat(damage(10)).isLessThan(1.0);

        config.swap(RookConfig.of(registry, Map.of("checks." + key, "false")));

        assertThat(damage(10)).isEqualTo(1.0);
    }

    @Test
    void turningLastingMitigationsOffEndsThoseThatRun() {
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_LONG_STRONG);
        mitigateAt(0, Mitigation.BLOCK_BREAK_SHORT);
        config.swap(RookConfig.of(registry, Map.of("checks.lasting-mitigations", "false")));

        assertThat(damage(10)).isEqualTo(1.0);
        assertThat(mitigations.active(MitigationType.BLOCK_BREAK, 10 * MILLISECOND))
                .isTrue();
    }

    @Test
    void reportsALongMitigationAsItStartsAndAShortOneNever() {
        mitigateAt(0, Mitigation.ATTACK_SHORT);
        mitigateAt(10, Mitigation.ATTACK_DAMAGE_LONG);
        mitigateAt(5_000, Mitigation.ATTACK_DAMAGE_LONG);
        mitigateAt(30_000, Mitigation.ATTACK_DAMAGE_LONG);

        assertThat(trigger.calls().stream().filter(call -> call.startsWith("mitigated")))
                .containsExactly("mitigated ATTACK_DAMAGE_LONG", "mitigated ATTACK_DAMAGE_LONG");
    }

    @Test
    void aMitigationAnotherPluginCancelledDoesNotStart() {
        trigger.cancelEvents();
        mitigateAt(0, Mitigation.ATTACK_SHORT);

        assertThat(trigger.calls()).containsExactly("event ATTACK_SHORT");
        assertThat(mitigations.active(MitigationType.ATTACK, 10 * MILLISECOND)).isFalse();
    }

    @Test
    void aMitigationOfACheckEndsBeforeItsTimeAndStartsAgainWithTheNext() {
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);
        mitigations.end(Mitigation.ATTACK_DAMAGE_SHORT, Ending.by(() -> "Staff"), 100 * MILLISECOND);
        assertThat(damage(200)).isEqualTo(1.0);

        mitigateAt(300, Mitigation.ATTACK_DAMAGE_SHORT);
        assertThat(damage(400)).isEqualTo(0.75);
    }

    @Test
    void aPluginsMitigationIsAppliedWhereItIsTheStrongerUntilItsTimeOrItsEnd() {
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);
        mitigations.start(requested(0.25, Duration.ofMillis(500)), 0);
        RequestedMitigation unending = requested(0.9, null);
        mitigations.start(unending, 0);

        assertThat(damage(400)).isEqualTo(0.25);
        assertThat(damage(600)).isEqualTo(0.75);
        assertThat(damage(60_000)).isEqualTo(0.9);
        mitigations.end(unending, Ending.by(() -> "Staff"), 60_000 * MILLISECOND);
        assertThat(damage(60_000)).isEqualTo(1.0);
    }

    @Test
    void aPluginsMitigationOfTheLongestDurationDoesNotEndAtOnce() {
        mitigations.start(requested(0.5, ChronoUnit.FOREVER.getDuration()), 100 * MILLISECOND);

        assertThat(damage(60_000)).isEqualTo(0.5);
    }

    @ParameterizedTest
    @EnumSource(names = {"CHECK", "MITIGATION"})
    void anExemptPlayerIsNotMitigated(Exempt from) {
        exempt(from, ExemptionScope.EVERY_CHECK);

        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);

        assertThat(damage(10)).isEqualTo(1.0);
        assertThat(trigger.calls()).isEmpty();
        assertThat(trigger.started()).isEmpty();
    }

    @Test
    void aPlayerExemptFromLastingMitigationsIsOnlyMitigatedForAMoment() {
        exempt(Exempt.LASTING_MITIGATION, ExemptionScope.EVERY_CHECK);

        for (Mitigation mitigation : Mitigation.values()) {
            if (mitigation.type() == MitigationType.ATTACK_DAMAGE) {
                mitigateAt(0, mitigation);
                assertThat(mitigations.active(mitigation, 10 * MILLISECOND)).isEqualTo(!mitigation.lasting());
            }
        }
    }

    @Test
    void aMitigationStopsOnceThePlayerIsExempt() {
        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);
        assertThat(damage(10)).isEqualTo(0.75);

        exempt(Exempt.MITIGATION, ExemptionScope.EVERY_CHECK);

        assertThat(damage(10)).isEqualTo(1.0);
    }

    @Test
    void anExemptionFromPunishmentsOrOfAnotherCheckStillMitigates() {
        exempt(Exempt.PUNISHMENT, ExemptionScope.EVERY_CHECK);
        exempt(Exempt.MITIGATION, ExemptionScope.of("another"));

        mitigateAt(0, Mitigation.ATTACK_DAMAGE_SHORT);

        assertThat(damage(10)).isEqualTo(0.75);
    }

    @Test
    void aMitigationStartsAtTheServerOnceATickHoweverManyFlagsItHas() {
        wholeServerTickAt(50);
        mitigateAt(60, Mitigation.ITEM_USE_SHORT);
        mitigateAt(70, Mitigation.ITEM_USE_LONG);
        assertThat(trigger.started()).containsExactly(MitigationType.ITEM_USE);

        wholeServerTickAt(100);
        mitigateAt(110, Mitigation.ITEM_USE_SHORT);
        assertThat(trigger.started()).containsExactly(MitigationType.ITEM_USE, MitigationType.ITEM_USE);
    }

    @Test
    void theItemUseOfAnExemptPlayerIsNotEnded() {
        wholeServerTickAt(50);
        session.onPlayerThread(player -> player.mitigations().endItemUse(MitigationTrigger.INFO));
        assertThat(trigger.started()).containsExactly(MitigationType.ITEM_USE);

        exempt(Exempt.CHECK, ExemptionScope.EVERY_CHECK);
        wholeServerTickAt(100);
        session.onPlayerThread(player -> player.mitigations().endItemUse(MitigationTrigger.INFO));
        assertThat(trigger.started()).hasSize(1);
    }

    @Test
    void theItemUseIsNotEndedWhereNothingIsMitigated() {
        config.swap(RookConfig.of(registry, Map.of("checks.mitigate", "false")));
        wholeServerTickAt(50);
        session.onPlayerThread(player -> player.mitigations().endItemUse(MitigationTrigger.INFO));
        assertThat(trigger.started()).isEmpty();
    }

    @Test
    void onlyACheckMitigatesWhileItIsCalled() {
        assertThatThrownBy(() -> mitigations.mitigate(Mitigation.ATTACK_SHORT))
                .isInstanceOf(IllegalStateException.class);
    }

    private static RequestedMitigation requested(double strength, @Nullable Duration duration) {
        return new RequestedMitigation(() -> "Test", "", duration, MitigationType.ATTACK_DAMAGE, strength);
    }

    private void exempt(Exempt from, ExemptionScope scope) {
        Exemption exemption = new Exemption(() -> "Test", "", Duration.ofMinutes(1), scope, Set.of(from));
        session.player().exemptions().start(exemption, session.nanos());
    }

    private void wholeServerTickAt(long millis) {
        session.advanceTo(millis * MILLISECOND);
        session.serverTick();
    }

    private void mitigateAt(long millis, Mitigation mitigation) {
        session.advanceTo(millis * MILLISECOND);
        trigger.atNext(Play.Serverbound.CLIENT_TICK_END, mitigation);
        client.tickEnd();
    }

    private void serverTickAt(long millis) {
        mitigations.serverTickStart(millis * MILLISECOND);
    }

    private boolean atServer(long millis) {
        return mitigations.activeAtServer(MitigationType.INVENTORY_CLICK, millis * MILLISECOND);
    }

    private double damage(long millis) {
        return mitigations.strength(MitigationType.ATTACK_DAMAGE, millis * MILLISECOND);
    }
}
