/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.punishment;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.event.RookPriority;
import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.punishment.event.RookCheckPunishmentEvent;
import ac.rook.api.punishment.event.RookPluginPunishmentEvent;
import ac.rook.api.punishment.event.RookPunishmentEvent;
import ac.rook.core.recording.Recording;
import ac.rook.core.recording.event.EventType;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PunishmentsTest {

    private static final RookPluginAlert SPECTATE =
            RookPluginAlert.builder("Spectate").reason("Recording").build();

    private final ApiSession session = new ApiSession();
    private final Plugin staff = new TestPlugin("Staff").plugin();
    private final List<RookCheckPunishmentEvent> heard = new ArrayList<>();

    @Test
    void aPunishmentIsHeardOnceWithItsCommandBeforeTheConsoleRunsIt() {
        session.api().events().subscribe(staff, RookCheckPunishmentEvent.class, event -> {
            assertThat(session.console()).isEmpty();
            heard.add(event);
        });
        session.join();

        session.tickEnd();
        session.tickEnd();
        session.tickEnd();

        assertThat(heard).singleElement().satisfies(event -> {
            assertThat(event.user().name()).isEqualTo("Steve");
            assertThat(event.violations()).isEqualTo(2);
            assertThat(event.command()).isEqualTo("kick Steve Cheat");
        });
        assertThat(session.console()).containsExactly("kick Steve Cheat");
    }

    @Test
    void aCancelledPunishmentDoesNotRun() {
        session.api().events().subscribe(staff, RookCheckPunishmentEvent.class, event -> event.cancelled(true));
        session.join();

        session.tickEnd();
        session.tickEnd();

        assertThat(session.console()).isEmpty();
    }

    @Test
    void whatAPluginChangesOfAPunishmentIsWhatRunsAndWhatTheNextListenerReads() {
        session.api()
                .events()
                .subscribe(
                        staff,
                        RookCheckPunishmentEvent.class,
                        event -> event.command("tempban %rk_player% 36h Cheating (%rk_check%)"));
        session.api()
                .events()
                .listen(staff, RookCheckPunishmentEvent.class)
                .priority(RookPriority.MONITOR)
                .subscribe(event -> {
                    heard.add(event);
                    assertThatThrownBy(() -> event.command("ban Steve")).isInstanceOf(IllegalStateException.class);
                });
        session.join();

        session.tickEnd();
        session.tickEnd();

        assertThat(session.console()).containsExactly("tempban Steve 36h Cheating (Cheat)");
        assertThat(heard)
                .singleElement()
                .satisfies(event -> assertThat(event.command()).isEqualTo("tempban Steve 36h Cheating (Cheat)"));
    }

    @Test
    void aPluginsPunishmentRunsACommandOfChecksYmlFilledFromItsViolation() {
        session.api().events().subscribe(staff, RookCheckPunishmentEvent.class, heard::add);
        session.join();
        session.tickEnd();

        session.api().punishments().punish(staff, session.user(), "ban", SPECTATE);

        assertThat(heard).isEmpty();
        assertThat(session.user().violations(session.api().checks().all().getFirst()))
                .isZero();
        assertThat(session.console()).containsExactly("ban Steve Spectate Staff Recording");
    }

    @Test
    void anotherPluginChangesAndCancelsAPluginsPunishment() {
        List<RookPunishmentEvent> all = new ArrayList<>();
        session.api().events().subscribe(staff, RookPunishmentEvent.class, event -> {
            all.add(event);
            event.cancelled(event.type() == RookPunishmentType.BAN);
            event.command("tempban %rk_player% 1d %rk_check%");
        });
        session.join();
        session.tickEnd();

        session.api().punishments().punish(staff, session.user(), "ban", SPECTATE);
        assertThat(session.console()).isEmpty();
        assertThat(session.user().violations(session.api().checks().all().getFirst()))
                .isEqualTo(1);

        session.api().punishments().punish(staff, session.user(), "kick", SPECTATE);
        assertThat(session.console()).containsExactly("tempban Steve 1d Spectate");
        assertThat(all.getLast()).isInstanceOfSatisfying(RookPluginPunishmentEvent.class, event -> {
            assertThat(event.plugin()).isSameAs(staff);
            assertThat(event.alert()).isSameAs(SPECTATE);
        });
    }

    @Test
    void aPluginPunishesByTypeAndKnowsWhetherItHappens() {
        session.join();
        assertThat(session.api().punishments().commands())
                .containsEntry("ban", RookPunishmentType.BAN)
                .containsEntry("kick", RookPunishmentType.KICK);

        assertThat(session.api().punishments().punish(staff, session.user(), RookPunishmentType.BAN, SPECTATE))
                .isTrue();
        assertThat(session.console()).containsExactly("ban Steve Spectate Staff Recording");

        session.api().events().subscribe(staff, RookPunishmentEvent.class, event -> event.cancelled(true));
        assertThat(session.api().punishments().punish(staff, session.user(), RookPunishmentType.BAN, SPECTATE))
                .isFalse();
        assertThat(session.console()).hasSize(1);
        assertThatThrownBy(() ->
                        session.api().punishments().punish(staff, session.user(), RookPunishmentType.MUTE, SPECTATE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No command of the type MUTE in checks.yml");
    }

    @Test
    void aCommandChecksYmlDoesNotHaveFails() {
        session.join();

        assertThatThrownBy(() -> session.api().punishments().punish(staff, session.user(), "mute", SPECTATE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No command mute in checks.yml");
        assertThat(session.console()).isEmpty();
    }

    @Test
    void aPlayerRecordedAsCheatingIsNotPunished() {
        ApiSession recorded = new ApiSession(new CheatingRecording());
        recorded.api().events().subscribe(staff, RookCheckPunishmentEvent.class, heard::add);
        recorded.join();

        recorded.tickEnd();
        recorded.tickEnd();

        assertThat(recorded.sent()).hasSize(2);
        assertThat(heard).isEmpty();
        assertThat(recorded.console()).isEmpty();
    }

    private static final class CheatingRecording implements Recording {

        @Override
        public boolean punishes() {
            return false;
        }

        @Override
        public void serverTickStart(long nanos) {}

        @Override
        public void serverTickEnd(long nanos) {}

        @Override
        public <E> void event(EventType<E> type, E event, long nanos) {}

        @Override
        public void note(String key, String value, long nanos) {}
    }
}
