/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import ac.rook.api.event.RookListener;
import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.api.recording.event.RookRecordingDeleteEvent;
import ac.rook.api.recording.event.RookRecordingSaveEvent;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.recording.RecordingThread;
import ac.rook.plugin.recording.TestRecording;
import ac.rook.plugin.recording.event.RecordingEvents;
import ac.rook.plugin.recording.storage.TestStorageListener;
import ac.rook.plugin.recording.storage.local.LocalStorage;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class UnsavedRecordingsTest {

    private static final String NAME = "20261229-100000-Steve-0123abcd";
    private static final long MAX_BYTES = 1_000_000;

    private final RecordingReader reader = new RecordingReader(TestRecording.CODECS);
    private final TestPlugin core = new TestPlugin("Core");
    private final BlockingQueue<RookRecordingDeleteEvent> heard = new LinkedBlockingQueue<>();

    @TempDir
    private Path root;

    private ApiSession session;
    private RecordingEvents events;

    @BeforeEach
    void join() {
        session = new ApiSession();
        events = new RecordingEvents(session.events(), session.users());
        session.join();
    }

    @Test
    void aPluginHasTheFileAndTheFlagsBeforeItIsDeleted() throws Exception {
        List<Boolean> there = new ArrayList<>();
        listen(event -> {
            there.add(Files.exists(event.file()));
            heard.add(event);
        });

        Path file = recording(NAME);
        end(files(MAX_BYTES), closed(file, null));

        RookRecordingDeleteEvent event = heard.poll(10, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(there).containsExactly(true);
        assertThat(event.user().uuid()).isEqualTo(ApiSession.PLAYER);
        assertThat(event.recording().id()).isEqualTo(NAME + "-plugin");
        assertThat(event.recording().reason()).contains(RookRecordingSaveReason.PLUGIN);
        assertThat(event.recording().flags()).containsExactly(Map.entry("attack.reach", 3));
        assertThat(event.recording().savedFor()).isEmpty();
        awaitDeleted(file);
    }

    @Test
    void aListenerMayMoveTheFileAndOneThatThrowsLeavesNothing() throws Exception {
        Path kept = root.resolve("kept.rook");
        listen(event -> {
            if (event.recording().id().startsWith(NAME)) {
                assertThat(event.file().toFile().renameTo(kept.toFile())).isTrue();
            }
            heard.add(event);
            throw new IllegalStateException("the bucket is gone");
        });
        PaperRecordingFiles files = files(MAX_BYTES);
        Path moved = recording(NAME);
        Path other = recording("20261229-110000-Steve-0123abcd");

        end(files, closed(moved, null));
        end(files, closed(other, null));

        awaitDeleted(moved);
        awaitDeleted(other);
        assertThat(kept).isNotEmptyFile();
    }

    @Test
    void aSlowListenerHoldsUpNoOtherRecordingAndFillsNoDisk() throws Exception {
        CompletableFuture<Void> uploaded = new CompletableFuture<>();
        listen(event -> {
            heard.add(event);
            uploaded.join();
        });
        Path slow = recording(NAME);
        Path tooMuch = recording("20261229-110000-Steve-0123abcd");
        PaperRecordingFiles files = files(Files.size(slow) + 1);

        end(files, closed(slow, null));
        assertThat(heard.poll(10, TimeUnit.SECONDS)).isNotNull();
        end(files, closed(tooMuch, null));

        awaitDeleted(tooMuch);
        assertThat(slow).exists();
        assertThat(heard).isEmpty();
        uploaded.complete(null);
        awaitDeleted(slow);
    }

    @Test
    void oneThatIsSavedOrThatNobodyMayKeepIsNotPassedOn() throws Exception {
        listen(heard::add);
        List<String> saved = new ArrayList<>();
        CountDownLatch saves = new CountDownLatch(1);
        session.api().events().subscribe(core.plugin(), RookRecordingSaveEvent.class, event -> {
            saved.add(event.recording().id());
            saves.countDown();
        });
        PaperRecordingFiles files = files(MAX_BYTES);
        Path discarded = recording("20261229-110000-Steve-0123abcd");

        session.onConnection(
                user -> files.discard(user, closed(discarded, null)).run());
        end(files, closed(recording(NAME), SaveReason.PUNISHED));

        assertThat(saves.await(10, TimeUnit.SECONDS)).isTrue();
        assertThat(saved).containsExactly(NAME + "-punished");
        assertThat(discarded).doesNotExist();
        assertThat(heard).isEmpty();
    }

    private void listen(RookListener<RookRecordingDeleteEvent> listener) {
        session.api().events().subscribe(core.plugin(), RookRecordingDeleteEvent.class, listener);
    }

    private void end(PaperRecordingFiles files, ClosedRecording closed) {
        session.onConnection(user -> files.end(user, closed).run());
    }

    private Path recording(String name) throws IOException {
        SessionSummary summary = new SessionSummary(Map.of("attack.reach", 3), 0, 0);
        return TestRecording.of(ApiSession.PLAYER, "Steve").closed(root.resolve("open/" + name + ".rook"), summary);
    }

    private static ClosedRecording closed(Path file, @Nullable SaveReason reason) {
        return new ClosedRecording(file, ApiSession.PLAYER, "Steve", null, reason);
    }

    private PaperRecordingFiles files(long maxQueuedBytes) {
        LocalStorage storage =
                new LocalStorage(root, new WorkFolder(root), session.config(), reader, new TestStorageListener());
        return new PaperRecordingFiles(
                new OpenRecordings(root),
                new RecordingSaver(storage, reader, new DamagedRecordings(root)),
                new UnsavedRecordings(reader, maxQueuedBytes),
                () -> "duels-1",
                new RecordingThread(),
                events);
    }

    private static void awaitDeleted(Path file) throws InterruptedException {
        for (int tries = 0; Files.exists(file) && tries < 1000; tries++) {
            Thread.sleep(10);
        }
        assertThat(file).doesNotExist();
    }
}
