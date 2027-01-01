/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.upkeep;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.open.DamagedRecordings;
import ac.rook.plugin.recording.open.OpenRecordings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CrashRecoveryTest {

    private static final TestRecording STEVE = TestRecording.of(new UUID(1, 1), "Steve");
    private static final Instant NOW = Instant.parse("2026-12-19T12:00:00Z");

    private final List<ClosedRecording> recovered = new ArrayList<>();

    @TempDir
    Path root;

    @Test
    void closesWhatWasOpenWithWhyItIsSaved() throws IOException {
        Path punished = STEVE.unclosed(open("20261219-100000-Steve-0a1b2c3d.rook"), "punished");
        Path flagged = STEVE.unclosed(open("20261219-100500-Steve-1a2b3c4d.rook"), "flag");
        Files.createFile(open("20261219-101000-Steve-2a3b4c5d.rook"));

        recover();

        assertThat(recovered).extracting(ClosedRecording::path).containsExactly(punished, flagged);
        assertThat(recovered).extracting(ClosedRecording::reason).containsExactly(SaveReason.PUNISHED, null);
        assertThat(ends(punished).end()).hasValueSatisfying(end -> {
            assertThat(end.reason()).isEqualTo("recovered after a crash");
            assertThat(end.nanos()).isEqualTo(7);
        });
        assertThat(new OpenRecordings(root).unclosed()).containsExactly(punished, flagged);
    }

    // wherever the server stopped writing, it is either recovered or moved away, and never fails a second start
    @Test
    void aFileCutOffAnywhereIsNeverInTheWay() throws IOException {
        byte[] whole = Files.readAllBytes(STEVE.unclosed(open("whole.rook"), "punished"));
        Files.delete(open("whole.rook"));
        for (int length = 0; length <= whole.length; length++) {
            Path file = open("20261219-100000-Steve-0a1b2c3d.rook");
            Files.write(file, Arrays.copyOf(whole, length));
            recovered.clear();

            recover();

            assertThat(Files.exists(file)).as("cut off at " + length).isEqualTo(!recovered.isEmpty());
            if (!recovered.isEmpty()) {
                assertThat(ends(file).end()).isPresent();
            }
        }
    }

    @Test
    void movesWhatIsNoRecordingAwayAndDeletesItLater() throws IOException {
        Files.write(open("20261219-100000-Steve-0a1b2c3d.rook"), new byte[64]);

        recover();
        Path damaged = root.resolve("damaged/20261219-100000-Steve-0a1b2c3d.rook");
        assertThat(damaged).exists();

        new DamagedRecordings(root).deleteOlderThan(NOW.minusSeconds(1));
        assertThat(damaged).exists();
        new DamagedRecordings(root).deleteOlderThan(NOW.plus(Duration.ofDays(1)));
        assertThat(damaged).doesNotExist();
    }

    @Test
    void deletesWhatAnOlderRookLeftAndLeavesWhatANewerOneDid() throws IOException {
        Path newer = open("newer.rook");
        Files.write(open("older.rook"), new byte[] {(byte) 0x89, 'R', 'O', 'O', 'K', '\r', '\n', 0x1A, 2, 0});
        Files.write(newer, new byte[] {(byte) 0x89, 'R', 'O', 'O', 'K', '\r', '\n', 0x1A, 127, 0});

        recover();

        assertThat(new OpenRecordings(root).unclosed()).containsExactly(newer);
        assertThat(root.resolve("damaged")).doesNotExist();
    }

    // the server stopped before it was moved to its place
    @Test
    void oneThatAPluginSavedStaysSaved() throws IOException {
        Path saved = STEVE.closed(
                open("20261219-100000-Steve-0a1b2c3d.rook"), new PluginSave("Network", "Banned").entries());

        recover();

        assertThat(recovered).extracting(ClosedRecording::reason).containsExactly(SaveReason.PLUGIN);
        assertThat(ends(saved).end())
                .hasValueSatisfying(
                        end -> assertThat(PluginSave.of(end.summary())).contains(new PluginSave("Network", "Banned")));
    }

    private void recover() throws IOException {
        CheckRegistry checks = CheckRegistry.standard();
        ConfigHolder config = new ConfigHolder(RookConfig.defaults(checks));
        new CrashRecovery(TestRecording.CODECS, config, new DamagedRecordings(root))
                .recover(new OpenRecordings(root).unclosed(), NOW, recovered::add);
    }

    private Path open(String name) throws IOException {
        return Files.createDirectories(root.resolve("open")).resolve(name);
    }

    private static RecordingEnds ends(Path file) throws IOException {
        return new RecordingReader(TestRecording.CODECS).ends(file);
    }
}
