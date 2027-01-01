/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.mitigation;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.mitigation.RookMitigationEndReason;
import ac.rook.api.mitigation.RookMitigationRequest;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.api.mitigation.event.RookCheckMitigationEvent;
import ac.rook.api.mitigation.event.RookMitigationEndEvent;
import ac.rook.api.mitigation.event.RookMitigationEvent;
import ac.rook.api.mitigation.event.RookPluginMitigationEvent;
import ac.rook.api.user.event.RookQuitEvent;
import ac.rook.api.user.event.RookUserEvent;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MitigationsTest {

    private static final long MILLISECOND = 1_000_000L;

    private final ApiSession session = new ApiSession();
    private final TestPlugin staff = new TestPlugin("Staff");

    @BeforeEach
    void join() {
        session.join();
    }

    @Test
    void anotherPluginHearsACheckMitigationAndCancelsIt() {
        List<RookCheckMitigationEvent> heard = new ArrayList<>();
        session.api().events().subscribe(staff.plugin(), RookCheckMitigationEvent.class, event -> {
            heard.add(event);
            event.cancelled(true);
        });

        session.tickEnd();

        assertThat(heard).singleElement().satisfies(event -> {
            assertThat(event.user()).isSameAs(session.user());
            assertThat(event.check().id()).isEqualTo("cheat");
            assertThat(event.type()).isEqualTo(RookMitigationType.ATTACK);
            assertThat(event.factor()).isZero();
            assertThat(event.duration()).contains(Duration.ofMillis(200));
        });
        assertThat(attacksCancelledAt(0)).isFalse();
    }

    @Test
    void aCheckMitigationEndsThroughTheApiAndStartsAgainWithTheNextFlag() {
        session.tickEnd();
        RookMitigation mitigation = session.user().mitigations().active().getFirst();
        assertThat(mitigation.check()).map(RookCheck::id).contains("cheat");
        assertThat(mitigation.remaining()).contains(Duration.ofMillis(200));

        mitigation.end(staff.plugin());
        assertThat(mitigation.active()).isFalse();
        assertThat(attacksCancelledAt(0)).isFalse();

        session.tickEnd();
        assertThat(attacksCancelledAt(0)).isTrue();
    }

    @Test
    void aRequestEndsWithItsTime() {
        RookMitigation mitigation = start(RookMitigationRequest.of(RookMitigationType.ATTACK)
                .lasting(Duration.ofSeconds(3))
                .reason("Frozen"));

        assertThat(mitigation.plugin()).contains(staff.plugin());
        assertThat(mitigation.remaining()).contains(Duration.ofSeconds(3));
        assertThat(attacksCancelledAt(2_999)).isTrue();
        assertThat(attacksCancelledAt(3_000)).isFalse();
        session.advanceTo(3_000 * MILLISECOND);
        assertThat(mitigation.active()).isFalse();
        assertThat(session.user().mitigations().active()).isEmpty();
    }

    @Test
    void aRequestWithNoDurationEndsWhereItIsEnded() {
        RookMitigation mitigation = start(RookMitigationRequest.of(RookMitigationType.ATTACK));
        assertThat(mitigation.remaining()).isEmpty();
        assertThat(attacksCancelledAt(3_600_000)).isTrue();

        mitigation.end(staff.plugin());

        assertThat(mitigation.active()).isFalse();
        assertThat(attacksCancelledAt(0)).isFalse();
    }

    @Test
    void aRequestEndsWithItsPluginAndWithTheConnection() {
        RookMitigation ofStaff = start(RookMitigationRequest.of(RookMitigationType.ATTACK));
        RookMitigation ofAnother = session.user()
                .mitigations()
                .start(new TestPlugin("Arena").plugin(), RookMitigationRequest.of(RookMitigationType.GLIDE))
                .orElseThrow();

        session.disable(staff);
        assertThat(ofStaff.active()).isFalse();
        assertThat(ofAnother.active()).isTrue();

        session.quit();
        assertThat(ofAnother.active()).isFalse();
    }

    @Test
    void ofTwoRequestsOfOneTypeTheStrongerIsApplied() {
        start(RookMitigationRequest.scaled(RookMitigationType.ATTACK_DAMAGE, 0.5));
        start(RookMitigationRequest.scaled(RookMitigationType.ATTACK_DAMAGE, 0.25)
                .lasting(Duration.ofSeconds(1)));

        assertThat(session.player().mitigations().strength(MitigationType.ATTACK_DAMAGE, 0))
                .isEqualTo(0.25);
        assertThat(session.player().mitigations().strength(MitigationType.ATTACK_DAMAGE, 1_000 * MILLISECOND))
                .isEqualTo(0.5);
    }

    @Test
    void anotherPluginHearsARequestAmongAllMitigations() {
        List<RookMitigationEvent> heard = new ArrayList<>();
        session.api().events().subscribe(new TestPlugin("Arena").plugin(), RookMitigationEvent.class, heard::add);

        start(RookMitigationRequest.scaled(RookMitigationType.DEFENSE, 0.8));
        start(RookMitigationRequest.of(RookMitigationType.SHIELD));

        assertThat(heard)
                .extracting(RookMitigationEvent::type)
                .containsExactly(RookMitigationType.DEFENSE, RookMitigationType.SHIELD);
        assertThat(session.player().mitigations().strength(MitigationType.DEFENSE, 0))
                .isEqualTo(0.8);
        assertThat(session.player().mitigations().activeAtServer(MitigationType.SHIELD, 0))
                .isTrue();
    }

    @Test
    void aMitigationThatRunsOutIsOverOnceAndOneThatGoesOnIsNot() {
        List<RookMitigationEndEvent> over = hearEnds();
        session.tickEnd();
        session.advanceTo(150 * MILLISECOND);
        session.tickEnd();
        RookMitigation ofPlugin =
                start(RookMitigationRequest.of(RookMitigationType.GLIDE).lasting(Duration.ofMillis(100)));

        serverTickAt(250);
        assertThat(over).singleElement().satisfies(event -> {
            assertThat(event.mitigation()).isEqualTo(ofPlugin);
            assertThat(event.reason()).isEqualTo(RookMitigationEndReason.EXPIRED);
            assertThat(event.endedBy()).isEmpty();
        });

        serverTickAt(350);
        serverTickAt(400);
        assertThat(over).hasSize(2);
        assertThat(over.getLast().mitigation().check()).map(RookCheck::id).contains("cheat");
        assertThat(over.getLast().mitigation().active()).isFalse();
        assertThat(over.getLast().reason()).isEqualTo(RookMitigationEndReason.EXPIRED);
    }

    @Test
    void theEndNamesThePluginThatEndedItAndTheOneThatWasDisabled() {
        TestPlugin arena = new TestPlugin("Arena");
        List<RookMitigationEndEvent> over = hearEnds();
        session.tickEnd();
        RookMitigation ofCheck = session.user().mitigations().active().getFirst();
        RookMitigation ofStaff = start(RookMitigationRequest.of(RookMitigationType.GLIDE));
        start(RookMitigationRequest.of(RookMitigationType.SLOT));
        start(RookMitigationRequest.of(RookMitigationType.SETBACK));

        ofCheck.end(arena.plugin());
        ofStaff.end(arena.plugin());
        ofStaff.end(arena.plugin());
        session.disable(staff);

        assertThat(over)
                .extracting(RookMitigationEndEvent::reason)
                .containsExactly(
                        RookMitigationEndReason.ENDED,
                        RookMitigationEndReason.ENDED,
                        RookMitigationEndReason.PLUGIN_DISABLED);
        assertThat(over)
                .extracting(RookMitigationEndEvent::endedBy)
                .containsExactly(Optional.of(arena.plugin()), Optional.of(arena.plugin()), Optional.empty());
    }

    @Test
    void everyMitigationIsOverBeforeThePlayerQuits() {
        List<RookUserEvent> heard = new ArrayList<>();
        Plugin watcher = new TestPlugin("Watcher").plugin();
        session.api().events().subscribe(watcher, RookMitigationEndEvent.class, heard::add);
        session.api().events().subscribe(watcher, RookQuitEvent.class, heard::add);
        session.tickEnd();
        start(RookMitigationRequest.of(RookMitigationType.GLIDE));

        session.quit();

        assertThat(heard).hasSize(3);
        assertThat(heard.subList(0, 2))
                .allSatisfy(event -> assertThat(event)
                        .isInstanceOfSatisfying(
                                RookMitigationEndEvent.class,
                                end -> assertThat(end.reason()).isEqualTo(RookMitigationEndReason.QUIT)));
        assertThat(heard.getLast()).isInstanceOf(RookQuitEvent.class);
    }

    @Test
    void aRequestAnotherPluginCancelsNeverStarts() {
        session.api()
                .events()
                .subscribe(staff.plugin(), RookPluginMitigationEvent.class, event -> event.cancelled(true));

        List<RookMitigationEndEvent> over = hearEnds();

        assertThat(session.user()
                        .mitigations()
                        .start(staff.plugin(), RookMitigationRequest.of(RookMitigationType.ATTACK)))
                .isEmpty();

        assertThat(attacksCancelledAt(0)).isFalse();
        session.quit();
        assertThat(over).isEmpty();
    }

    @Test
    void aTypeAPluginDoesNotCancelFails() {
        assertThatThrownBy(() -> RookMitigationRequest.of(RookMitigationType.TICK))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RookMitigationRequest.of(RookMitigationType.DEFENSE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private List<RookMitigationEndEvent> hearEnds() {
        List<RookMitigationEndEvent> over = new ArrayList<>();
        Plugin watcher = new TestPlugin("Watcher").plugin();
        session.api().events().subscribe(watcher, RookMitigationEndEvent.class, over::add);
        return over;
    }

    private void serverTickAt(long millis) {
        session.advanceTo(millis * MILLISECOND);
        RookPlayer player = session.player();
        session.onConnection(_ -> player.serverTicks().serverTickStart(millis * MILLISECOND));
    }

    private RookMitigation start(RookMitigationRequest request) {
        return session.user().mitigations().start(staff.plugin(), request).orElseThrow();
    }

    private boolean attacksCancelledAt(long millis) {
        return session.player().mitigations().active(MitigationType.ATTACK, millis * MILLISECOND);
    }
}
