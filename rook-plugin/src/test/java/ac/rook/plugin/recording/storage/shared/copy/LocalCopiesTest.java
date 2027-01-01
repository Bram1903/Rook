/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared.copy;

import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LocalCopiesTest {

    private static final UUID STEVE = new UUID(1, 1);
    private static final Instant NOW = Instant.now();
    private static final RecordingId MANUAL = recording("20261219-100000-Steve-legit", RecordingKind.MANUAL);
    private static final RecordingId PUNISHED = recording("20261219-110000-Steve-punished", RecordingKind.AUTOMATIC);
    private static final RecordingId FLAGGED = recording("20261219-120000-Steve-flagged", RecordingKind.AUTOMATIC);

    @TempDir
    Path folder;

    private LocalCopies copies;

    @BeforeEach
    void create() {
        copies = new LocalCopies(folder);
    }

    @Test
    void whatIsStoredGoesBeforeWhatWaits() throws IOException {
        add(FLAGGED, Duration.ofHours(3));
        add(MANUAL, Duration.ofHours(1));
        copies.markStored(MANUAL);

        assertThat(copies.deleteAbove(150, NOW)).isEmpty();

        assertThat(copies.find(MANUAL)).isEmpty();
        assertThat(copies.waiting()).containsExactly(FLAGGED);
    }

    @Test
    void ofWhatWaitsAPunishmentAndARequestedOneGoLast() throws IOException {
        add(MANUAL, Duration.ofHours(3));
        add(PUNISHED, Duration.ofHours(2));
        add(FLAGGED, Duration.ofHours(1));

        assertThat(copies.deleteAbove(100, NOW)).containsExactly(FLAGGED, PUNISHED);

        assertThat(copies.waiting()).containsExactly(MANUAL);
    }

    // or a replay that is opened now would lose its file, and what waits would go in its place
    @Test
    void whatIsInUseNeitherGoesNorCounts() throws IOException {
        add(FLAGGED, Duration.ofHours(1));
        add(PUNISHED, Duration.ofHours(1));
        copies.markStored(PUNISHED);
        assertThat(copies.use(PUNISHED)).isPresent();

        assertThat(copies.deleteAbove(100, NOW)).isEmpty();

        assertThat(copies.find(PUNISHED)).isPresent();
        assertThat(copies.find(FLAGGED)).isPresent();
    }

    @Test
    void whatIsStoredGoesAWeekAfterItsLastUse() throws IOException {
        add(FLAGGED, Duration.ofDays(8));
        add(PUNISHED, Duration.ofDays(8));
        add(MANUAL, Duration.ofDays(6));
        copies.markStored(PUNISHED);
        copies.markStored(MANUAL);

        copies.deleteUnused(NOW);

        assertThat(copies.find(PUNISHED)).isEmpty();
        assertThat(copies.find(MANUAL)).isPresent();
        assertThat(copies.waiting()).containsExactly(FLAGGED);
    }

    private void add(RecordingId recording, Duration age) throws IOException {
        Path added = copies.add(recording, Files.write(folder.resolve("new"), new byte[100]));
        Files.setLastModifiedTime(added, FileTime.from(NOW.minus(age)));
    }

    private static RecordingId recording(String name, RecordingKind kind) {
        return new RecordingId(RecordingName.of(name).orElseThrow(), kind, STEVE);
    }
}
