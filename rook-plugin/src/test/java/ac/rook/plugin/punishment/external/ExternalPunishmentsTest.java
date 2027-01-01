/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.punishment.event.RookExternalPunishmentEvent;
import ac.rook.core.recording.Recording;
import ac.rook.core.recording.event.EventType;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.integration.ban.LiteBansIntegration;
import ac.rook.plugin.punishment.external.issuer.Issuer;
import ac.rook.plugin.punishment.external.issuer.RunningCommand;
import litebans.api.Entry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalPunishmentsTest {

    private final List<String> recorded = new ArrayList<>();
    private final ApiSession session = new ApiSession(new Recording() {
        @Override
        public void serverTickStart(long nanos) {}

        @Override
        public void serverTickEnd(long nanos) {}

        @Override
        public <E> void event(EventType<E> type, E event, long nanos) {
            recorded.add(type.describe(event));
        }

        @Override
        public void note(String key, String value, long nanos) {
            recorded.add("note " + key + " " + value);
        }
    });
    private final List<RookExternalPunishmentEvent> heard = new ArrayList<>();
    private final ExternalPunishments punishments = new ExternalPunishments(
            session.users(),
            session.events(),
            session.rookCommands(),
            new RecentPlayers(Duration.ofSeconds(5), session::nanos));

    @BeforeEach
    void join() {
        session.join();
        session.api().events().subscribe(session.rook().plugin(), RookExternalPunishmentEvent.class, heard::add);
        recorded.clear();
    }

    @Test
    void aBanIsRecordedAndHeardOnceWithTheKickThatFollowsIt() {
        new LiteBansIntegration(punishments).entryAdded(new Banned(new UUID(3, 4).toString(), "Alex"));
        add(RookPunishmentType.KICK, Optional.empty());

        assertThat(recorded)
                .containsExactly("external-punishment: type BAN, words LiteBans by Alex for 7d: Unfair advantage");
        assertThat(heard).singleElement().satisfies(event -> {
            assertThat(event.user().uuid()).isEqualTo(ApiSession.PLAYER);
            assertThat(event.source()).isEqualTo("LiteBans");
            assertThat(event.type()).isEqualTo(RookPunishmentType.BAN);
            assertThat(event.issuedBy()).contains("Alex");
            assertThat(event.duration()).contains(Duration.ofDays(7));
        });
    }

    @Test
    void whatRooksCommandDidIsNotAnotherPunishmentButWhatStaffDidIs() {
        session.tickEnd();
        session.tickEnd();
        assertThat(session.console()).containsExactly("kick Steve Cheat");
        recorded.clear();

        new LiteBansIntegration(punishments).entryAdded(new Banned("CONSOLE", "Console"));
        assertThat(recorded).isEmpty();
        assertThat(heard).isEmpty();

        add(RookPunishmentType.KICK, Optional.of(new Issuer("Alex", true)));
        assertThat(heard).hasSize(1);
    }

    @Test
    void theKickOfRooksCommandIsRooksWhateverWasTypedJustBefore() {
        RunningCommand typed = new RunningCommand(() -> 1, () -> 0);
        typed.started(new Issuer("Alex", true), ExternalPunishment.SERVER, "kick Steve");

        session.rookCommands().run(ApiSession.PLAYER, () -> kickByServer(typed.issuerOfKick("Server", "Steve")));
        assertThat(recorded).isEmpty();
        assertThat(heard).isEmpty();

        kickByServer(Optional.of(new Issuer("CONSOLE", false)));
        assertThat(recorded).containsExactly("external-punishment: type KICK, words Server by CONSOLE: Spam");
    }

    @Test
    void aMuteIsANoteAndNoReasonToSaveTheRecording() {
        add(RookPunishmentType.MUTE, Optional.of(new Issuer("Alex", true)));

        assertThat(recorded).containsExactly("note external-punishment MUTE Bans by Alex: Spam");
        assertThat(heard).hasSize(1);
    }

    private void kickByServer(Optional<Issuer> by) {
        punishments.add(
                ApiSession.PLAYER,
                new ExternalPunishment(
                        ExternalPunishment.SERVER, RookPunishmentType.KICK, "Spam", by, Optional.empty()));
    }

    private void add(RookPunishmentType type, Optional<Issuer> by) {
        punishments.add(ApiSession.PLAYER, new ExternalPunishment("Bans", type, "Spam", by, Optional.empty()));
    }

    private static final class Banned extends Entry {

        private static final long WEEK = Duration.ofDays(7).toMillis();

        private Banned(String executorUuid, String executor) {
            super(
                    1,
                    "ban",
                    ApiSession.PLAYER.toString(),
                    "",
                    "Unfair advantage",
                    executorUuid,
                    executor,
                    null,
                    null,
                    null,
                    0,
                    WEEK,
                    "*",
                    "",
                    (byte) 0,
                    false,
                    false,
                    true);
        }

        @Override
        public long getDuration() {
            return WEEK;
        }

        @Override
        public String getDurationString() {
            return "";
        }

        @Override
        public long getRemainingDuration(long now) {
            return WEEK;
        }

        @Override
        public String getRemainingDurationString(long now) {
            return "";
        }

        @Override
        public String getRandomID() {
            return "";
        }

        @Override
        public boolean isExpired(long now) {
            return false;
        }

        @Override
        public boolean isPermanent() {
            return false;
        }

        @Override
        public int getTemplateID() {
            return -1;
        }

        @Override
        public String getTemplateName() {
            return "";
        }

        @Override
        public boolean hasTemplate() {
            return false;
        }
    }
}
