/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.shared;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.storage.RecordingQuery;
import ac.rook.plugin.recording.storage.RecordingStore;
import ac.rook.plugin.recording.storage.TestStorageListener;
import ac.rook.plugin.recording.storage.layout.ObjectRecordingStore;
import ac.rook.plugin.recording.storage.shared.copy.LocalCopies;
import ac.rook.plugin.storage.failure.StorageFailure;
import ac.rook.plugin.storage.object.folder.FolderObjects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SharedStorageTest {

    private static final UUID STEVE = new UUID(1, 1);
    private static final UnavailableStore DOWN = new UnavailableStore(StorageFailure.DENIED, "down");

    private final RecordingReader reader = new RecordingReader(TestRecording.CODECS);
    private final TestStorageListener heard = new TestStorageListener();
    private final String recent = RecordingName.open(Instant.now(), "Steve", "0a1b2c3d") + "-punished";

    @TempDir
    Path folder;

    @Test
    void anotherServerFindsAndLoadsIt() throws IOException {
        SharedStorage first = server("first", network());
        save(first, "first", recent);
        first.close();

        SharedStorage lobby = server("lobby", network());
        RecordingDetails found =
                lobby.store().find(new RecordingQuery.OfName("Steve")).getFirst();
        Path file = lobby.file(found).orElseThrow();

        assertThat(file).startsWith(folder.resolve("lobby/downloads"));
        assertThat(reader.ends(file).end()).isPresent();
        assertThat(found.server()).contains("skywars-1");
        lobby.close();
        assertThat(heard.stored()).containsExactly(recent);
    }

    @Test
    void whatWasNotStoredIsStoredAtTheNextStartAndOnlyOnce() throws IOException {
        SharedStorage broken = server("first", DOWN);
        save(broken, "first", recent);
        broken.close();
        assertThat(heard.stored()).isEmpty();

        restart("first", network());
        restart("first", network());

        assertThat(heard.stored()).containsExactly(recent);
        assertThat(found()).containsExactly(recent);
    }

    // as with a container that starts again from its image
    @Test
    void aFileTheStorageHasAlreadyIsOnlyMarked() throws IOException {
        SharedStorage first = server("first", network());
        save(first, "first", recent);
        first.close();
        SharedStorage image = server("image", DOWN);
        save(image, "image", recent);
        image.close();
        heard.stored().clear();

        restart("image", network());

        assertThat(heard.stored()).isEmpty();
        assertThat(new LocalCopies(folder.resolve("image")).waiting()).isEmpty();
    }

    @Test
    void anAutomaticOnePastTheDaysIsDeletedAndNotStored() throws IOException {
        String old = RecordingName.open(Instant.now().minus(Duration.ofDays(20)), "Steve", "0a1b2c3d") + "-punished";
        SharedStorage image = server("image", DOWN);
        save(image, "image", old);
        image.close();

        restart("image", network());

        assertThat(found()).isEmpty();
        assertThat(new LocalCopies(folder.resolve("image")).waiting()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 9, 40})
    void aDamagedOneIsSetAsideAndTheOthersAreStored(int bytes) throws IOException {
        String cut = RecordingName.open(Instant.now().minusSeconds(60), "Steve", "1a2b3c4d") + "-punished";
        SharedStorage broken = server("first", DOWN);
        save(broken, "first", cut);
        save(broken, "first", recent);
        broken.close();
        Path file = folder.resolve("first/uploads/automatic/players/" + STEVE + "/" + cut + ".rook");
        Files.write(file, Arrays.copyOf(Files.readAllBytes(file), bytes));

        restart("first", network());

        assertThat(found()).containsExactly(recent);
        assertThat(folder.resolve("first/damaged"))
                .isDirectoryContaining(aside -> aside.toString().contains(cut));
        assertThat(new LocalCopies(folder.resolve("first")).waiting()).isEmpty();
    }

    @Test
    void aLostMarkOnlyStoresItOnceMore() throws IOException {
        SharedStorage first = server("first", network());
        save(first, "first", recent);
        first.close();
        Files.delete(folder.resolve("first/uploads/automatic/players/" + STEVE + "/" + recent + ".rook.stored"));

        restart("first", network());

        assertThat(found()).containsExactly(recent);
        assertThat(new LocalCopies(folder.resolve("first")).waiting()).isEmpty();
    }

    @Test
    void aRecordingDamagedInTheStorageIsNeverPlayed() throws IOException {
        SharedStorage first = server("first", network());
        save(first, "first", recent);
        first.close();
        Path inStorage = folder.resolve("network/automatic/players/" + STEVE + "/" + recent + ".rook");
        byte[] damaged = Files.readAllBytes(inStorage);
        damaged[damaged.length / 2] ^= 1;
        Files.write(inStorage, damaged);

        SharedStorage lobby = server("lobby", network());
        RecordingDetails found =
                lobby.store().find(new RecordingQuery.Named(recent)).getFirst();

        assertThatThrownBy(() -> lobby.file(found)).hasMessageContaining("damaged");
        assertThat(folder.resolve("lobby/downloads"))
                .satisfiesAnyOf(
                        path -> assertThat(path).doesNotExist(),
                        path -> assertThat(path).isEmptyDirectory());
        lobby.close();
    }

    @Test
    void whatIsStoredAsTheServerStopsIsHeardAtTheNextStart() throws IOException {
        SharedStorage first = server("first", network());
        save(first, "first", recent);
        heard.stop();
        first.close();
        assertThat(found()).containsExactly(recent);

        TestStorageListener next = new TestStorageListener();
        for (int start = 0; start < 2; start++) {
            SharedStorage again = server("first", network(), next);
            again.resume();
            again.close();
        }

        assertThat(next.stored()).containsExactly(recent);
    }

    // a container of the same image has the same file open at each start
    @Test
    void aRecoveredOneTheStorageHasIsNotStoredAgain() throws IOException {
        SharedStorage first = server("first", network());
        save(first, "first", recent);
        first.close();
        heard.stored().clear();

        SharedStorage image = server("image", network());
        image.saveEarlier(details("image", recent), folder.resolve("image/open/" + recent + ".rook"));
        image.resume();
        image.close();

        assertThat(heard.stored()).isEmpty();
        assertThat(new LocalCopies(folder.resolve("image")).waiting()).isEmpty();
    }

    @Test
    void aDeletedOneIsAlsoGoneFromThisServer() throws IOException {
        SharedStorage first = server("first", network());
        save(first, "first", recent);
        first.close();
        RecordingDetails details =
                first.store().find(new RecordingQuery.Named(recent)).getFirst();
        assertThat(first.copy(details)).isPresent();

        first.delete(details);

        assertThat(first.copy(details)).isEmpty();
        assertThat(found()).isEmpty();
    }

    @Test
    void oneDeletedWhileItIsStoredIsGone() throws IOException {
        SharedStorage[] server = new SharedStorage[1];
        server[0] = server("first", new DuringSave(network(), details -> server[0].delete(details)));
        save(server[0], "first", recent);
        server[0].start();
        server[0].close();

        assertThat(found()).isEmpty();
        assertThat(heard.stored()).isEmpty();
    }

    @Test
    void aMarkThatFailsStoresItNoSecondTime() throws IOException {
        Path mark = folder.resolve("first/uploads/automatic/players/" + STEVE + "/" + recent + ".rook.stored");
        List<String> saves = new ArrayList<>();
        SharedStorage first = server("first", new DuringSave(network(), details -> {
            saves.add(details.name().text());
            Files.createDirectories(mark.resolve("in the way"));
        }));
        save(first, "first", recent);
        first.start();
        first.close();

        assertThat(saves).containsExactly(recent);
        assertThat(heard.stored()).containsExactly(recent);
    }

    private void restart(String name, RecordingStore store) throws IOException {
        SharedStorage server = server(name, store);
        server.resume();
        server.start();
        server.close();
    }

    private SharedStorage server(String name, RecordingStore store) {
        return server(name, store, heard);
    }

    private SharedStorage server(String name, RecordingStore store, TestStorageListener listener) {
        ConfigHolder config =
                new ConfigHolder(RookConfig.of(CheckRegistry.standard(), Map.of("recordings.delete-after-days", "14")));
        return new SharedStorage(new WorkFolder(folder.resolve(name)), store, config, reader, listener);
    }

    private ObjectRecordingStore network() {
        return new ObjectRecordingStore(new FolderObjects(folder.resolve("network")), reader);
    }

    private List<String> found() throws IOException {
        return network().find(new RecordingQuery.Newest()).stream()
                .map(details -> details.name().text())
                .toList();
    }

    private void save(SharedStorage storage, String server, String name) throws IOException {
        storage.save(details(server, name), folder.resolve(server + "/open/" + name + ".rook"), (_, _) -> {});
    }

    // of a file it writes to the open ones
    private RecordingDetails details(String server, String name) throws IOException {
        Path file = TestRecording.of(STEVE, "Steve").closed(folder.resolve(server + "/open/" + name + ".rook"));
        RecordingId recording = new RecordingId(RecordingName.of(name).orElseThrow(), RecordingKind.AUTOMATIC, STEVE);
        return RecordingDetails.of(recording, Files.size(file), reader.ends(file));
    }
}
