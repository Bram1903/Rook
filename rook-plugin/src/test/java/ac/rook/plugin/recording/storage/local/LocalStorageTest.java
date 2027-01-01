/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.local;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.open.DamagedRecordings;
import ac.rook.plugin.recording.open.RecordingSaver;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.TestStorageListener;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LocalStorageTest {

    private static final UUID STEVE = new UUID(1, 1);
    private static final Instant NOW = Instant.parse("2026-12-19T12:00:00Z");
    private static final RecordingRequest LEGIT = new RecordingRequest(RecordingLabel.LEGIT, "Staff");

    private final RecordingReader reader = new RecordingReader(TestRecording.CODECS);
    private final TestStorageListener heard = new TestStorageListener();

    @TempDir
    Path root;

    @Test
    void deletesOneNotSavedAndMovesASavedOneToItsPlayer() throws IOException {
        LocalStorage storage = storage(14, 4096);

        assertThat(save(storage, "20261219-100000-Steve", null, null)).isEmpty();
        assertThat(save(storage, "20261219-100500-Steve", null, SaveReason.FLAGGED))
                .contains(root.resolve("automatic/players/" + STEVE + "/20261219-100500-Steve-flagged.rook"));
        assertThat(save(storage, "20261219-101000-Steve", LEGIT, SaveReason.FLAGGED))
                .contains(root.resolve("manual/players/" + STEVE + "/20261219-101000-Steve-legit.rook"));

        assertThat(root.resolve("open")).isEmptyDirectory();
        assertThat(names(storage)).containsExactly("20261219-101000-Steve-legit", "20261219-100500-Steve-flagged");
    }

    @Test
    void deletesAutomaticOnesPastTheDaysAndNoneWithZero() throws IOException {
        LocalStorage storage = storage(14, 4096);
        save(storage, "20261129-100000-Steve", null, SaveReason.PUNISHED);
        save(storage, "20261129-110000-Steve", LEGIT, null);
        save(storage, "20261205-000100-Steve", null, SaveReason.PUNISHED);

        storage(0, 4096).cleanUp(NOW);
        assertThat(names(storage)).hasSize(3);
        storage.cleanUp(NOW);

        assertThat(names(storage)).containsExactly("20261205-000100-Steve-punished", "20261129-110000-Steve-legit");
    }

    @Test
    void theSizeOfWhatRunsBeforeSavedCounts() throws IOException {
        LocalStorage before = storage(14, 0);
        save(before, "20261218-100000-Steve", null, SaveReason.FLAGGED);
        save(before, "20261219-100000-Steve", null, SaveReason.FLAGGED);
        Path large = before.file(
                        before.store().find(new RecordingQuery.Newest()).getLast())
                .orElseThrow();
        Files.write(large, new byte[2 << 20]);
        before.checkLimits();
        assertThat(names(before)).hasSize(2);

        LocalStorage storage = storage(14, 1);
        storage.resume();
        storage.checkLimits();

        assertThat(names(storage)).containsExactly("20261219-100000-Steve-flagged");
    }

    @Test
    void movesWhatAnOlderRookSavedOnceAndLeavesWhatItCannotRead() throws IOException {
        TestRecording steve = TestRecording.of(STEVE, "Steve");
        steve.closed(root.resolve("manual/20261218-100000-Steve-legit.rook"));
        steve.closed(root.resolve("automatic/20261219/20261219-100000-Steve-0a1b2c3d-flagged.rook"));
        Path damaged = Files.write(root.resolve("manual/20261218-110000-Steve-legit.rook"), new byte[64]);
        LocalStorage storage = storage(14, 4096);

        storage.resume();
        storage.resume();

        assertThat(names(storage))
                .containsExactly("20261219-100000-Steve-0a1b2c3d-flagged", "20261218-100000-Steve-legit");
        assertThat(root.resolve("automatic/20261219")).doesNotExist();
        assertThat(damaged).exists();
    }

    @Test
    void deletesOnlyTheFileThatWasSent() throws IOException {
        LocalStorage storage = storage(14, 4096);
        save(storage, "20261219-100000-Steve", null, SaveReason.FLAGGED);
        Path sent =
                save(storage, "20261219-110000-Steve", null, SaveReason.FLAGGED).orElseThrow();

        storage.deleteSent(sent);

        assertThat(names(storage)).containsExactly("20261219-100000-Steve-flagged");
    }

    // as a change of storage.yml leaves them, and one that cannot be read is not in the way of the others
    @Test
    void takesWhatAnotherStorageNeverGot() throws IOException {
        TestRecording steve = TestRecording.of(STEVE, "Steve");
        Path uploads = root.resolve("uploads/automatic/players/" + STEVE);
        Path damaged = Files.createDirectories(uploads).resolve("20261219-100000-Steve-flagged.rook");
        Files.write(damaged, new byte[64]);
        steve.closed(uploads.resolve("20261219-110000-Steve-flagged.rook"));
        LocalStorage storage = storage(14, 4096);

        storage.resume();

        assertThat(names(storage)).containsExactly("20261219-110000-Steve-flagged");
        assertThat(damaged).doesNotExist();
        assertThat(root.resolve("damaged")).isNotEmptyDirectory();
    }

    @Test
    void aPluginKnowsTheFileBeforeItHearsThatItIsStored() throws IOException {
        List<Integer> storedBefore = new ArrayList<>();
        LocalStorage storage = storage(14, 4096);
        Path file = TestRecording.of(STEVE, "Steve").closed(root.resolve("open/20261219-100000-Steve.rook"));

        new RecordingSaver(storage, reader, new DamagedRecordings(root))
                .save(
                        new ClosedRecording(file, STEVE, "Steve", null, SaveReason.FLAGGED),
                        (_, _) -> storedBefore.add(heard.stored().size()));

        assertThat(storedBefore).containsExactly(0);
        assertThat(heard.stored()).containsExactly("20261219-100000-Steve-flagged");
    }

    @Test
    void whatAPluginAddsCountsForTheLimitOnce() throws IOException {
        LocalStorage storage = storage(14, 1);
        Path file = TestRecording.of(STEVE, "Steve").closed(root.resolve("kept.rook"));
        RecordingId id = new RecordingId(
                RecordingName.of("20261219-100000-Steve-plugin").orElseThrow(), RecordingKind.AUTOMATIC, STEVE);
        RecordingDetails large = new RecordingDetails(id, 700_000, new LinkedHashMap<>());

        storage.add(large, file);
        storage.add(large, file);
        storage.checkLimits();
        assertThat(names(storage)).containsExactly("20261219-100000-Steve-plugin");

        RecordingId later = new RecordingId(
                RecordingName.of("20261219-110000-Steve-plugin").orElseThrow(), RecordingKind.AUTOMATIC, STEVE);
        storage.add(new RecordingDetails(later, 700_000, new LinkedHashMap<>()), file);
        storage.checkLimits();
        assertThat(names(storage)).containsExactly("20261219-110000-Steve-plugin");
        assertThat(file).exists();
    }

    @Test
    void oneWithoutDetailsIsSavedAsWell() throws IOException {
        Files.createDirectories(root.resolve("automatic"));
        Files.createFile(root.resolve("automatic/days"));
        LocalStorage storage = storage(14, 4096);

        assertThat(save(storage, "20261219-100500-Steve", null, SaveReason.FLAGGED))
                .isPresent();

        assertThat(heard.stored()).containsExactly("20261219-100500-Steve-flagged");
    }

    private Optional<Path> save(
            LocalStorage storage, String name, @Nullable RecordingRequest request, @Nullable SaveReason reason)
            throws IOException {
        Path file = TestRecording.of(STEVE, "Steve").closed(root.resolve("open/" + name + ".rook"));
        List<Path> saved = new ArrayList<>();
        new RecordingSaver(storage, reader, new DamagedRecordings(root))
                .save(new ClosedRecording(file, STEVE, "Steve", request, reason), (_, saves) -> saved.add(saves));
        return saved.stream().findFirst();
    }

    private static List<String> names(LocalStorage storage) throws IOException {
        return storage.store().find(new RecordingQuery.Newest()).stream()
                .map(details -> details.name().text())
                .toList();
    }

    private LocalStorage storage(int days, int maxMebibytes) {
        ConfigHolder config = new ConfigHolder(RookConfig.of(
                CheckRegistry.standard(),
                Map.of(
                        "recordings.delete-after-days",
                        Integer.toString(days),
                        "recordings.max-size-mb",
                        Integer.toString(maxMebibytes))));
        return new LocalStorage(root, new WorkFolder(root), config, reader, heard);
    }
}
