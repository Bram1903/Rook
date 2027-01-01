/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording;

import ac.rook.api.RookRegistration;
import ac.rook.api.recording.RookRecordingStatus;
import ac.rook.api.recording.RookRecordings;
import ac.rook.api.recording.entry.RookChatEntry;
import ac.rook.api.recording.entry.RookEventEntry;
import ac.rook.api.recording.entry.RookFlagEntry;
import ac.rook.api.recording.entry.RookRecordingEntry;
import ac.rook.api.recording.event.RookRecordingDiscardEvent;
import ac.rook.api.recording.event.RookRecordingEndEvent;
import ac.rook.api.recording.event.RookRecordingStartEvent;
import ac.rook.api.recording.store.RookRecordingQuery;
import ac.rook.api.recording.store.RookRecordingStorage;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.api.user.RookUser;
import ac.rook.core.recording.PluginEntry;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.playback.alert.RecordedAlerts;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.recording.TestRecording;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class RecordingsTest {

    private final Plugin network = new TestPlugin("Network").plugin();
    private final List<Boolean> automatic = new ArrayList<>();

    @TempDir
    private Path folder;

    private RecordedSession recorded;
    private ApiSession session;
    private RookRecordings recordings;

    @BeforeEach
    void join() {
        recorded = new RecordedSession(folder);
        session = new ApiSession(recorded);
        recordings = session.api().recordings();
        session.api()
                .events()
                .subscribe(network, RookRecordingStartEvent.class, event -> automatic.add(event.automatic()));
        session.join();
    }

    @Test
    void aStoppedRecordingIsOverOnceAlsoWhereThePlayerLeavesAfterIt() {
        List<RookUser> over = over();
        RookUser user = session.user();

        recordings.stop(network, user);
        assertThat(over).containsExactly(user);
        session.quit();
        assertThat(over).containsExactly(user);
    }

    @Test
    void aRecordingIsOverAsThePlayerLeaves() {
        List<RookUser> over = over();
        RookUser user = session.user();

        assertThat(over).isEmpty();
        session.quit();
        assertThat(over).containsExactly(user);
    }

    @Test
    void aPluginSavesARecordingThatWouldBeDeleted() throws Exception {
        List<Boolean> saved = new ArrayList<>();
        session.api().events().subscribe(network, RookRecordingDiscardEvent.class, event -> {
            event.save(network, "Banned by the network");
            event.save(network, "Again");
            saved.add(event.saved());
        });

        session.quit();

        assertThat(saved).containsExactly(true);
        assertThat(recorded.closed())
                .singleElement()
                .satisfies(closed -> assertThat(closed.reason()).isEqualTo(SaveReason.PLUGIN));
        assertThat(recorded.ends().end().orElseThrow().summary())
                .containsEntry("saved.by", "Network")
                .containsEntry("saved.for", "Banned by the network");
    }

    @Test
    void aRecordingNoPluginSavesIsDeleted() {
        List<RookUser> dropped = dropped();
        RookUser user = session.user();

        session.quit();

        assertThat(dropped).containsExactly(user);
        assertThat(recorded.closed())
                .singleElement()
                .satisfies(closed -> assertThat(closed.saved()).isFalse());
    }

    @Test
    void aRecordingThatIsSavedAnywayIsNotAboutToBeDeleted() {
        List<RookUser> dropped = dropped();

        recordings.start(network, session.user());
        session.quit();

        assertThat(dropped).isEmpty();
        assertThat(recorded.closed())
                .singleElement()
                .satisfies(closed -> assertThat(closed.saved()).isTrue());
    }

    private List<RookUser> dropped() {
        List<RookUser> dropped = new ArrayList<>();
        session.api().events().subscribe(network, RookRecordingDiscardEvent.class, event -> dropped.add(event.user()));
        return dropped;
    }

    private List<RookUser> over() {
        List<RookUser> over = new ArrayList<>();
        session.api().events().subscribe(network, RookRecordingEndEvent.class, event -> over.add(event.user()));
        return over;
    }

    @Test
    void aRunningRecordingBecomesARequestedOneAndIsStoppedWithThePluginsName() {
        RookUser user = session.user();
        assertThat(recordings.status(user)).isEqualTo(RookRecordingStatus.AUTOMATIC);

        recordings.start(network, user);
        recordings.start(network, user);
        assertThat(recordings.status(user)).isEqualTo(RookRecordingStatus.REQUESTED);
        assertThat(automatic).containsExactly(true, false);

        recordings.stop(network, user);
        assertThat(recordings.status(user)).isEqualTo(RookRecordingStatus.NOT_RECORDED);
        assertThat(recorded.closed())
                .singleElement()
                .satisfies(closed -> assertThat(closed.request().startedBy()).isEqualTo("Network"));
    }

    @Test
    void aPlayerAnotherPluginLeavesOutIsNotRecordedAndNothingIsKept() {
        session.quit();
        int before = recorded.closed().size();
        session.api().events().subscribe(network, RookRecordingStartEvent.class, event -> event.cancelled(true));

        session.join();

        assertThat(recordings.status(session.user())).isEqualTo(RookRecordingStatus.NOT_RECORDED);
        assertThat(recorded.closed().subList(before, recorded.closed().size()))
                .singleElement()
                .satisfies(closed -> assertThat(closed.saved()).isFalse());
    }

    @Test
    void aRequestAnotherPluginCancelsLeavesTheRecordingAsRookBeganIt() {
        session.api().events().subscribe(network, RookRecordingStartEvent.class, event -> event.cancelled(true));

        assertThat(recordings.start(network, session.user())).isFalse();

        assertThat(recordings.status(session.user())).isEqualTo(RookRecordingStatus.AUTOMATIC);
        assertThat(recordings.note(network, session.user(), "Reported")).isTrue();
        assertThat(recordings.stop(network, session.user())).isTrue();
        assertThat(recordings.stop(network, session.user())).isFalse();
        assertThat(recordings.note(network, session.user(), "Reported")).isFalse();
    }

    @Test
    void aPlayerNotRecordedWaitsForTheirNextConnectionUntilItIsStopped() {
        RookUser user = session.user();
        recordings.stop(network, user);

        recordings.start(network, user);
        assertThat(recordings.status(user)).isEqualTo(RookRecordingStatus.WAITING);

        recordings.stop(network, user);
        assertThat(recordings.status(user)).isEqualTo(RookRecordingStatus.NOT_RECORDED);
    }

    @Test
    void aPlayerWhoLeftIsNotRecorded() {
        RookUser user = session.user();
        session.quit();

        recordings.start(network, user);
        recordings.note(network, user, "Reported by Alex");

        assertThat(recordings.status(user)).isEqualTo(RookRecordingStatus.NOT_RECORDED);
    }

    @Test
    void whatAPluginWritesIsInTheReplayAndKeepsNoRecording() throws Exception {
        RookUser user = session.user();
        recordings.write(network, user, reach("3.1 blocks", 4));
        recordings.write(network, user, reach("3.4 blocks", 5));
        recordings.write(
                network,
                user,
                RookRecordingEntry.event("Kit").data("arena", "Desert").build());
        recordings.write(
                network, user, RookRecordingEntry.event("State").hidden().build());
        recordings.write(network, user, RookRecordingEntry.chat("Alex", "gg").build());
        session.quit();

        assertThat(recorded.closed())
                .singleElement()
                .satisfies(closed -> assertThat(closed.saved()).isFalse());
        RecordedAlerts alerts = RecordedAlerts.read(recorded.source());
        assertThat(alerts.firstFlags()).singleElement().satisfies(flags -> {
            assertThat(flags.source()).isEqualTo("Other");
            assertThat(flags.check()).isEqualTo("Reach");
            assertThat(flags.level()).isEqualTo(5);
            assertThat(flags.count()).isEqualTo(2);
            assertThat(flags.details()).isEqualTo("3.4 blocks");
            assertThat(flags.data()).containsExactly(Map.entry("ping", "48 ms"), Map.entry("age", "3"));
        });
        List<PluginEntry> entries = alerts.between(-1, Long.MAX_VALUE).stream()
                .filter(RecordedAlert.Entry.class::isInstance)
                .map(alert -> ((RecordedAlert.Entry) alert).entry())
                .toList();
        assertThat(entries).extracting(PluginEntry::name).containsExactly("Reach", "Reach", "Kit", "State", "Alex");
        assertThat(RecordingEntries.of(entries.getFirst())).isInstanceOfSatisfying(RookFlagEntry.class, flag -> {
            assertThat(flag.check()).isEqualTo("Reach");
            assertThat(flag.source()).isEqualTo("Other");
            assertThat(flag.details()).isEqualTo("3.1 blocks");
            assertThat(flag.violations()).isEqualTo(4);
        });
        assertThat(RecordingEntries.of(entries.get(2))).isInstanceOfSatisfying(RookEventEntry.class, kit -> {
            assertThat(kit.name()).isEqualTo("Kit");
            assertThat(kit.source()).isEqualTo("Network");
            assertThat(kit.hidden()).isFalse();
            assertThat(kit.data()).isEqualTo(Map.of("arena", "Desert"));
        });
        assertThat(RecordingEntries.of(entries.get(3)))
                .isInstanceOfSatisfying(
                        RookEventEntry.class,
                        state -> assertThat(state.hidden()).isTrue());
        assertThat(RecordingEntries.of(entries.getLast())).isInstanceOfSatisfying(RookChatEntry.class, chat -> {
            assertThat(chat.sender()).isEqualTo("Alex");
            assertThat(chat.message()).isEqualTo("gg");
        });
    }

    @Test
    void onePluginAtATimeStoresTheRecordings() throws Exception {
        TestPlugin other = new TestPlugin("Other");
        RookRegistration first = recordings.registerStorage(network, new NoStorage());
        assertThat(recordings.storage().find(RookRecordingQuery.newest())).isEmpty();

        assertThatIllegalStateException().isThrownBy(() -> recordings.registerStorage(other.plugin(), new NoStorage()));
        first.close();
        recordings.registerStorage(other.plugin(), new NoStorage());
        session.disable(other);

        assertThatIOException().isThrownBy(() -> recordings.storage().find(RookRecordingQuery.newest()));
    }

    @Test
    void aPluginSavesOneItKeptUnderTheSameId() throws Exception {
        KeptStorage storage = new KeptStorage();
        recordings.registerStorage(network, storage);
        Path file = TestRecording.of(ApiSession.PLAYER, "Steve").closed(folder.resolve("kept.rook"));
        RookStoredRecording kept = recordings.stored(Map.of(
                "id",
                "20261229-100000-Steve-0123abcd-plugin",
                "player.uuid",
                ApiSession.PLAYER.toString(),
                "bytes",
                Long.toString(Files.size(file)),
                "summary.mitigations",
                "2"));

        RookStoredRecording saved = recordings.save(network, kept, file, "Flagged reach, looks legit");

        assertThat(storage.saved).containsExactly(saved.id()).containsExactly(kept.id());
        assertThat(saved.savedBy()).contains("Network");
        assertThat(saved.savedFor()).contains("Flagged reach, looks legit");
        assertThat(file).exists();
        assertThatIllegalArgumentException().isThrownBy(() -> recordings.save(network, kept, file, " "));
        Files.write(file, new byte[] {1}, StandardOpenOption.APPEND);
        assertThatIOException().isThrownBy(() -> recordings.save(network, kept, file, "Damaged"));
    }

    private static RookRecordingEntry reach(String details, int level) {
        return RookRecordingEntry.flag("Reach")
                .source("Other")
                .details(details)
                .violations(level)
                .data("ping", "48 ms")
                .data("age", "3")
                .build();
    }

    private static final class KeptStorage extends NoStorage {

        private final List<String> saved = new ArrayList<>();

        @Override
        public void save(RookStoredRecording recording, Path file) {
            saved.add(recording.id());
        }
    }

    private static class NoStorage implements RookRecordingStorage {

        @Override
        public void save(RookStoredRecording recording, Path file) {}

        @Override
        public List<RookStoredRecording> find(RookRecordingQuery query) {
            return List.of();
        }

        @Override
        public boolean load(RookStoredRecording recording, Path target) {
            return false;
        }

        @Override
        public void delete(RookStoredRecording recording) {}
    }
}
