/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.layout;

import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.storage.object.ObjectStore;
import ac.rook.plugin.storage.object.folder.FolderObjects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

class ObjectRecordingStoreTest {

    private static final UUID STEVE = new UUID(1, 1);
    private static final UUID ALEX = new UUID(2, 2);
    private static final String OLD = "20261219-100000-Steve-0a1b2c3d-punished";
    private static final String MANUAL = "20261220-100000-Steve-1a2b3c4d-legit";
    private static final String OTHER = "20261220-110000-Alex-2a3b4c5d-flagged";

    private final RecordingReader reader = new RecordingReader(TestRecording.CODECS);

    @TempDir
    Path folder;

    private ObjectStore objects;
    private ObjectRecordingStore store;

    @BeforeEach
    void save() throws IOException {
        objects = createObjects();
        store = opened();
        save(OLD, RecordingKind.AUTOMATIC, STEVE, "Steve");
        save(MANUAL, RecordingKind.MANUAL, STEVE, "Steve");
        save(OTHER, RecordingKind.AUTOMATIC, ALEX, "Alex");
    }

    @Test
    void findsThemByPlayerByNameAndNewestFirst() throws IOException {
        assertThat(found(new RecordingQuery.OfPlayer(STEVE))).containsExactly(MANUAL, OLD);
        assertThat(found(new RecordingQuery.OfName("sTeVe"))).containsExactly(MANUAL, OLD);
        assertThat(found(new RecordingQuery.OfName("Stev"))).isEmpty();
        assertThat(found(new RecordingQuery.Named(OTHER))).containsExactly(OTHER);
        assertThat(found(new RecordingQuery.Named("../" + OTHER))).isEmpty();
        assertThat(found(new RecordingQuery.Newest())).containsExactly(OTHER, MANUAL, OLD);
    }

    @Test
    void aSecondSaveChangesNothing() throws IOException {
        save(OLD, RecordingKind.AUTOMATIC, STEVE, "Steve");

        assertThat(found(new RecordingQuery.OfPlayer(STEVE))).containsExactly(MANUAL, OLD);
    }

    @Test
    void theDetailsAreThoseOfTheRecording() throws IOException {
        RecordingDetails details = opened().find(new RecordingQuery.Named(OLD)).getFirst();

        assertThat(details.server()).contains("skywars-1");
        assertThat(details.length())
                .hasValueSatisfying(length -> assertThat(length).hasSeconds(90));
        assertThat(details.summary())
                .hasValueSatisfying(summary -> assertThat(summary.totalFlags()).isEqualTo(3));
    }

    @Test
    void detailsSomebodyDeletedAreRestoredFromTheRecording() throws IOException {
        List<RecordingDetails> before = opened().find(new RecordingQuery.OfPlayer(STEVE));
        objects.delete("automatic/days/20261219/" + OLD + ".json");
        store = opened();

        assertThat(found(new RecordingQuery.Newest())).containsExactly(OTHER, MANUAL);
        assertThat(found(new RecordingQuery.Named(OLD))).containsExactly(OLD);
        assertThat(opened().find(new RecordingQuery.OfPlayer(STEVE))).isEqualTo(before);
        assertThat(found(new RecordingQuery.Newest())).containsExactly(OTHER, MANUAL, OLD);
    }

    @Test
    void damagedDetailsAreRestoredToo() throws IOException {
        objects.put("automatic/days/20261219/" + OLD + ".json", new byte[] {'{', 0, 1});
        store = opened();

        assertThat(found(new RecordingQuery.OfPlayer(STEVE))).containsExactly(MANUAL, OLD);
    }

    @Test
    void aRecordingSomebodyDeletedIsGoneOnceItIsOpened() throws IOException {
        objects.delete("automatic/players/" + STEVE + "/" + OLD + ".rook");
        RecordingDetails left = store.find(new RecordingQuery.Named(OLD)).getFirst();

        assertThat(store.load(left, folder.resolve("loaded"))).isFalse();
        assertThat(found(new RecordingQuery.Named(OLD))).isEmpty();
    }

    @Test
    void loadsAndDeletesOne() throws IOException {
        RecordingDetails old = store.find(new RecordingQuery.Named(OLD)).getFirst();
        Path loaded = folder.resolve("loaded");

        assertThat(store.load(old, loaded)).isTrue();
        assertThat(loaded).hasSize(old.bytes());
        store.delete(old);
        store.delete(old);
        assertThat(found(new RecordingQuery.Newest())).containsExactly(OTHER, MANUAL);
    }

    @Test
    void theWeeklyCheckRestoresWhatWasDeletedAndDeletesWhatHasNoRecording() throws IOException {
        objects.delete("automatic/days/20261219/" + OLD + ".json");
        objects.delete("names/alex/" + ALEX);
        objects.delete("manual/players/" + STEVE + "/" + MANUAL + ".rook");
        store = opened();

        store.cleanUp(Instant.parse("2026-12-21T00:00:00Z"), 0);

        assertThat(found(new RecordingQuery.Newest())).containsExactly(OTHER, OLD);
        assertThat(found(new RecordingQuery.OfName("Alex"))).containsExactly(OTHER);
    }

    @Test
    void theCheckRunsOnceAWeekForAllServers() throws IOException {
        store.cleanUp(Instant.parse("2026-12-21T00:00:00Z"), 0);
        objects.delete("automatic/days/20261219/" + OLD + ".json");

        opened().cleanUp(Instant.parse("2026-12-27T23:00:00Z"), 0);
        assertThat(opened().find(new RecordingQuery.Newest())).hasSize(2);
        opened().cleanUp(Instant.parse("2026-12-28T00:00:00Z"), 0);
        assertThat(opened().find(new RecordingQuery.Newest())).hasSize(3);
    }

    @Test
    void deletesAutomaticOnesByTheirDayAndNoManualOne() throws IOException {
        store.cleanUp(Instant.parse("2027-01-02T23:59:00Z"), 14);
        assertThat(found(new RecordingQuery.Newest())).hasSize(3);
        store.cleanUp(Instant.parse("2027-01-10T00:00:00Z"), 14);

        assertThat(found(new RecordingQuery.Newest())).containsExactly(MANUAL);
        assertThat(found(new RecordingQuery.OfPlayer(ALEX))).isEmpty();
    }

    @Test
    void theCheckLeavesNothingBehind() throws IOException {
        store.check();

        List<String> left = new ArrayList<>();
        objects.list("test/", object -> left.add(object.key()));
        assertThat(left).isEmpty();
    }

    // or a check would delete whatever a link in the storage leads to
    @Test
    void theCheckDeletesOnlyItsOwnMarks() throws IOException {
        Path world = Files.createDirectories(folder.resolve("world"));
        Path level = Files.write(world.resolve("level.dat"), new byte[1]);
        ObjectStore linked = new FolderObjects(folder.resolve("linked"));
        linked.put("checked/2020-W01", new byte[0]);
        linked.put("checked/level.dat", new byte[1]);
        linked.put("checked/world/level.dat", new byte[1]);
        Files.createSymbolicLink(folder.resolve("linked/checked/link"), world);

        new ObjectRecordingStore(linked, reader).cleanUp(Instant.now(), 14);

        assertThat(level).exists();
        assertThat(linked.get("checked/2020-W01")).isEmpty();
        assertThat(linked.get("checked/level.dat")).isPresent();
        assertThat(linked.get("checked/world/level.dat")).isPresent();
    }

    @Test
    void aSizeNoRecordingHasIsNeverLoaded() {
        RecordingId recording = new RecordingId(RecordingName.of(OLD).orElseThrow(), RecordingKind.AUTOMATIC, STEVE);
        for (long bytes : new long[] {-1, Long.MAX_VALUE}) {
            RecordingDetails changed = new RecordingDetails(recording, bytes, new LinkedHashMap<>());

            assertThatIOException().isThrownBy(() -> store.load(changed, folder.resolve("loaded")));
        }
    }

    @Test
    void otherFilesAreLeftAlone() throws IOException {
        objects.put("automatic/players/" + STEVE + "/mine.rook", new byte[1]);
        objects.put("automatic/days/20261219/notes.txt", new byte[1]);

        assertThat(found(new RecordingQuery.OfPlayer(STEVE))).containsExactly(MANUAL, OLD);
        assertThat(found(new RecordingQuery.Newest())).containsExactly(OTHER, MANUAL, OLD);
        assertThat(objects.get("automatic/players/" + STEVE + "/mine.rook")).isPresent();
    }

    // or a storage that is gone for a moment would lose what is known of its recordings
    @Test
    void aReadThatFailsWritesNoDetails() throws IOException {
        List<RecordingDetails> before = opened().find(new RecordingQuery.OfPlayer(STEVE));
        objects.delete("automatic/days/20261219/" + OLD + ".json");

        assertThatIOException().isThrownBy(() -> failing().find(new RecordingQuery.OfPlayer(STEVE)));

        assertThat(opened().find(new RecordingQuery.OfPlayer(STEVE))).isEqualTo(before);
    }

    @Test
    void aCheckThatFailsRunsAgainLaterAndNotAtOnce() throws IOException {
        Instant now = Instant.now();
        objects.delete("automatic/days/20261219/" + OLD + ".json");
        assertThatIOException().isThrownBy(() -> failing().cleanUp(now, 0));

        opened().cleanUp(now, 0);
        assertThat(opened().find(new RecordingQuery.Newest())).hasSize(2);
        opened().cleanUp(now.plus(Duration.ofHours(7)), 0);

        assertThat(opened().find(new RecordingQuery.Newest())).hasSize(3);
    }

    ObjectStore createObjects() {
        return new FolderObjects(folder.resolve("storage"));
    }

    // with nothing cached
    private ObjectRecordingStore opened() {
        return new ObjectRecordingStore(objects, reader);
    }

    // where no recording can be read
    private ObjectRecordingStore failing() {
        ObjectStore failing = (ObjectStore) Proxy.newProxyInstance(
                ObjectStore.class.getClassLoader(), new Class<?>[] {ObjectStore.class}, (_, method, arguments) -> {
                    if (method.getName().equals("open")) {
                        throw new IOException("Connection reset");
                    }
                    try {
                        return method.invoke(objects, arguments);
                    } catch (InvocationTargetException failure) {
                        throw failure.getCause();
                    }
                });
        return new ObjectRecordingStore(failing, reader);
    }

    private List<String> found(RecordingQuery query) throws IOException {
        return store.find(query).stream().map(details -> details.name().text()).toList();
    }

    private void save(String name, RecordingKind kind, UUID uniqueId, String player) throws IOException {
        SessionSummary summary = new SessionSummary(Map.of("Reach", 3), 1, 1);
        Path file = TestRecording.of(uniqueId, player).closed(folder.resolve(name), summary);
        RecordingId recording = new RecordingId(RecordingName.of(name).orElseThrow(), kind, uniqueId);
        store.save(RecordingDetails.of(recording, Files.size(file), reader.ends(file)), file);
    }
}
