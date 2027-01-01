/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.store;

import ac.rook.api.recording.RookRecordingLabel;
import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.api.recording.store.RookRecordingNotAcceptedException;
import ac.rook.api.recording.store.RookRecordingQuery;
import ac.rook.api.recording.store.RookRecordingStorage;
import ac.rook.api.recording.store.RookStorageFullException;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.shared.RegisteredStore;
import ac.rook.plugin.storage.failure.StorageFailure;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class PluginStoreTest {

    private static final UUID STEVE = new UUID(1, 1);
    private static final RecordingDetails PUNISHED =
            details("20261219-100000-Steve-0a1b2c3d-punished", RecordingKind.AUTOMATIC);
    private static final RecordingDetails LEGIT = details("20261220-100000-Steve-1a2b3c4d-legit", RecordingKind.MANUAL);

    private final Database database = new Database();
    private final PluginStore store = new PluginStore("Network", database);

    @TempDir
    Path folder;

    @Test
    void whatAPluginStoresComesBackWhole() throws IOException {
        Path file = Files.write(folder.resolve("file"), new byte[] {1, 2, 3});
        store.save(PUNISHED, file);
        store.save(LEGIT, file);
        store.save(LEGIT, file);

        assertThat(store.find(new RecordingQuery.OfPlayer(STEVE))).containsExactly(LEGIT, PUNISHED);
        assertThat(store.find(new RecordingQuery.OfName("steve"))).hasSize(2);
        assertThat(store.find(new RecordingQuery.Named(PUNISHED.name().text()))).containsExactly(PUNISHED);
        assertThat(store.load(LEGIT, folder.resolve("loaded"))).isTrue();
        assertThat(folder.resolve("loaded")).hasBinaryContent(new byte[] {1, 2, 3});
        store.delete(LEGIT);
        assertThat(store.load(LEGIT, folder.resolve("loaded"))).isFalse();
    }

    @Test
    void aPluginReadsWhatIsKnownOfARecording() {
        RookStoredRecording punished = new PaperStoredRecording(PUNISHED);
        RookStoredRecording legit = new PaperStoredRecording(LEGIT);

        assertThat(punished.reason()).contains(RookRecordingSaveReason.PUNISHED);
        assertThat(punished.label()).isEmpty();
        assertThat(punished.server()).contains("skywars-1");
        assertThat(punished.start()).isEqualTo(Instant.parse("2026-12-19T10:00:00Z"));
        assertThat(punished.flags()).containsExactly(Map.entry("Reach", 3));
        assertThat(legit.reason()).contains(RookRecordingSaveReason.LABELLED);
        assertThat(legit.label()).contains(RookRecordingLabel.LEGIT);
        assertThat(PaperStoredRecording.of(legit.data())).isEqualTo(legit);
        assertThatIllegalArgumentException().isThrownBy(() -> PaperStoredRecording.of(Map.of("id", "one")));
    }

    @Test
    void whateverAPluginThrowsIsAFailureOfItsStorage() {
        assertThat(failure(new RookStorageFullException("disk"))).isEqualTo(StorageFailure.FULL);
        assertThat(failure(new IOException("no connection"))).isEqualTo(StorageFailure.UNREACHABLE);
        assertThat(failure(new IllegalStateException("bug"))).isEqualTo(StorageFailure.UNREACHABLE);
        assertThat(failure(new AssertionError("bug"))).isEqualTo(StorageFailure.UNREACHABLE);
        assertThat(failure(new InterruptedException("checked"))).isEqualTo(StorageFailure.UNREACHABLE);
        assertThat(failure(new RookRecordingNotAcceptedException("too large"))).isEqualTo(StorageFailure.NOT_ACCEPTED);
        assertThatThrownBy(() -> store.save(LEGIT, folder)).hasToString("Network: too large");
    }

    @Test
    void onlyOnePluginStoresThemAndAnotherMayOnceItIsGone() throws IOException {
        RegisteredStore registered = new RegisteredStore();
        PluginStore other = new PluginStore("Other", new Database());
        IOException none = catchThrowableOfType(IOException.class, () -> registered.find(new RecordingQuery.Newest()));
        assertThat(none).hasToString("no plugin has registered a storage");
        assertThat(StorageFailure.of(none)).isEqualTo(StorageFailure.UNREACHABLE);

        assertThat(registered.register(store)).isTrue();
        assertThat(registered.register(other)).isFalse();
        registered.unregister(other);
        assertThat(registered.find(new RecordingQuery.Newest())).isEmpty();
        registered.unregister(store);
        assertThat(registered.register(other)).isTrue();
    }

    private StorageFailure failure(Throwable thrown) {
        database.failure = thrown;
        return StorageFailure.of(catchThrowableOfType(IOException.class, () -> store.save(LEGIT, folder)));
    }

    private static RecordingDetails details(String name, RecordingKind kind) {
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        entries.put("player.name", "Steve");
        entries.put("server.name", "skywars-1");
        entries.putAll(new SessionSummary(Map.of("Reach", 3), 1, 1).entries());
        return new RecordingDetails(new RecordingId(RecordingName.of(name).orElseThrow(), kind, STEVE), 3, entries);
    }

    // also one that save does not declare, as a plugin in another language may
    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void throwAny(Throwable failure) throws E {
        throw (E) failure;
    }

    @Test
    void aReasonOfANewerRookIsLeftOut() {
        RookStoredRecording newer =
                new PaperStoredRecording(details("20261219-100000-Steve-0a1b2c3d-reported", RecordingKind.AUTOMATIC));

        assertThat(newer.reason()).isEmpty();
        assertThat(newer.label()).isEmpty();
        assertThat(newer.flags()).hasSize(1);
    }

    // as a plugin would write one, with a table of the id and the data
    private final class Database implements RookRecordingStorage {

        private final Map<String, Map<String, String>> rows = new LinkedHashMap<>();
        private @Nullable Throwable failure;

        @Override
        public void save(RookStoredRecording recording, Path file) throws IOException {
            if (failure != null) {
                throwAny(failure);
            }
            Files.copy(file, folder.resolve(recording.id()), StandardCopyOption.REPLACE_EXISTING);
            rows.put(recording.id(), recording.data());
        }

        @Override
        public List<RookStoredRecording> find(RookRecordingQuery query) {
            List<RookStoredRecording> found = new ArrayList<>();
            for (Map<String, String> row : rows.values()) {
                RookStoredRecording recording = PaperStoredRecording.of(row);
                boolean matches = query.id().map(recording.id()::equals).orElse(true)
                        && query.playerId().map(recording.playerId()::equals).orElse(true)
                        && query.playerName()
                                .map(recording.playerName()::equalsIgnoreCase)
                                .orElse(true);
                if (matches) {
                    found.add(recording);
                }
            }
            found.sort(Comparator.comparing(RookStoredRecording::start).reversed());
            return found;
        }

        @Override
        public boolean load(RookStoredRecording recording, Path target) throws IOException {
            if (!rows.containsKey(recording.id())) {
                return false;
            }
            Files.copy(folder.resolve(recording.id()), target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        }

        @Override
        public void delete(RookStoredRecording recording) {
            rows.remove(recording.id());
        }
    }
}
