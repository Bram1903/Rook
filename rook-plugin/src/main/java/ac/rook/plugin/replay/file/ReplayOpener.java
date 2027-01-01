/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.file;

import ac.rook.api.replay.RookReplayFailure;
import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.replay.playback.seek.Keyframes;
import ac.rook.core.replay.playback.seek.Playback;
import ac.rook.core.replay.recording.RecordingDamage;
import ac.rook.core.replay.recording.RecordingInfo;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.file.SavedRecording;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.block.BlockSounds;
import ac.rook.core.replay.scene.join.SceneJoin;
import ac.rook.core.replay.scene.join.SceneViewer;
import ac.rook.core.replay.scene.shared.SharedReplay;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.replay.alert.ReplayTime;
import ac.rook.plugin.text.FileSize;
import ac.rook.plugin.text.Placeholders;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.user.ProtocolUser;
import net.kyori.adventure.text.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

// on a thread of its own, on which the replay runs until it ends
public final class ReplayOpener {

    private final RookProtocol rookProtocol;
    private final ConfigHolder config;
    private final SavedRecordings recordings;
    private final ReplayJoins joins;
    private final RecordingReader reader = new RecordingReader(Codecs.ofSystem());
    private final BlockSounds blockSounds = new ServerBlockSounds();

    public ReplayOpener(RookProtocol rookProtocol, ConfigHolder config, SavedRecordings recordings, ReplayJoins joins) {
        this.rookProtocol = rookProtocol;
        this.config = config;
        this.recordings = recordings;
        this.joins = joins;
    }

    public void play(
            String name,
            Duration from,
            ProtocolUser viewer,
            Consumer<Component> progress,
            Consumer<OpenedReplay> opened) {
        ReplayText text = text();
        try {
            Optional<Path> file = file(name, progress);
            if (file.isEmpty()) {
                opened.accept(OpenedReplay.Failed.of(
                        RookReplayFailure.RECORDING_NOT_FOUND, text.noRecording(), "file", name));
            } else {
                play(file.get(), from, viewer, opened);
            }
        } catch (IOException unreadable) {
            RookLogger.LOG.warn("Failed to open recording {}: {}", name, unreadable.toString());
            opened.accept(OpenedReplay.Failed.of(
                    RookReplayFailure.RECORDING_NOT_READABLE, text.failed(), "cause", cause(unreadable)));
        } catch (RuntimeException failure) {
            RookLogger.LOG.error("Failed to open recording {}", name, failure);
            opened.accept(OpenedReplay.Failed.of(
                    RookReplayFailure.RECORDING_NOT_READABLE, text.failed(), "cause", failure.toString()));
        }
    }

    private Optional<Path> file(String name, Consumer<Component> progress) throws IOException {
        Optional<RecordingDetails> found = recordings.named(name);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        RecordingDetails recording = found.get();
        if (recordings.needsDownload(recording)) {
            progress.accept(Placeholders.message(
                    text().downloading(), "player", recording.player(), "size", FileSize.text(recording.bytes())));
        }
        return recordings.load(recording);
    }

    private void play(Path file, Duration from, ProtocolUser viewer, Consumer<OpenedReplay> opened) throws IOException {
        try (RecordingSource source = SavedRecording.open(file, reader, rookProtocol.codec())) {
            OpenedReplay replay = open(file, source, from, viewer);
            opened.accept(replay);
            if (replay instanceof OpenedReplay.Ready ready) {
                run(ready).ifPresent(opened);
            }
        }
    }

    private OpenedReplay open(Path file, RecordingSource source, Duration from, ProtocolUser viewer)
            throws IOException {
        ReplayText text = text();
        RecordingInfo info = source.info();
        Optional<SceneJoin> join = joins.of(source, viewer);
        if (join.isEmpty()) {
            return OpenedReplay.Failed.of(
                    RookReplayFailure.UNSUPPORTED_CLIENT,
                    text.otherRelease(),
                    "recorded",
                    info.release().name());
        }
        Keyframes keyframes = Keyframes.read(source, rookProtocol.codec());
        Optional<Playback> start = keyframes.start(info.startNanos() + from.toNanos());
        if (start.isEmpty()) {
            return noWorld(text, info, from);
        }
        Optional<SceneViewer> sceneViewer = join.get().viewer(start.get().world(), viewer);
        if (sceneViewer.isEmpty()) {
            return OpenedReplay.Failed.of(RookReplayFailure.OTHER_DATA_PACKS, text.otherDataPacks());
        }
        SceneContext context = new SceneContext(rookProtocol, source, sceneViewer.get(), blockSounds);
        List<Component> remarks = remarks(source, keyframes);
        return SharedReplay.open(context, keyframes, start.get())
                .<OpenedReplay>map(shared -> new OpenedReplay.Ready(shared, joins, file.toAbsolutePath(), remarks))
                .orElseGet(() -> noWorld(text, info, from));
    }

    private static OpenedReplay noWorld(ReplayText text, RecordingInfo info, Duration from) {
        return OpenedReplay.Failed.of(
                RookReplayFailure.NO_WORLD,
                text.inNoWorld(),
                "player",
                info.player(),
                "seconds",
                Long.toString(from.toSeconds()));
    }

    private List<Component> remarks(RecordingSource source, Keyframes keyframes) throws IOException {
        List<Component> remarks = new ArrayList<>();
        RecordingDamage damage = source.damage();
        damage.damagedNanos().ifPresent(nanos -> remarks.add(at(text().damaged(), nanos - keyframes.startNanos())));
        if (damage.cutOff()) {
            remarks.add(at(text().cutOff(), keyframes.endNanos() - keyframes.startNanos()));
        }
        return remarks;
    }

    private static Component at(Message message, long nanos) {
        return Placeholders.message(message, "time", ReplayTime.text(nanos));
    }

    // returns why it ended where it failed
    private Optional<OpenedReplay> run(OpenedReplay.Ready ready) {
        String cause = null;
        try {
            ready.replay().run();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (IOException unreadable) {
            RookLogger.LOG.warn("Failed to play recording {}: {}", ready.file().getFileName(), unreadable.toString());
            cause = cause(unreadable);
        } catch (RuntimeException failure) {
            RookLogger.LOG.error("Failed to play recording {}", ready.file().getFileName(), failure);
            cause = failure.toString();
        }
        return Optional.ofNullable(cause)
                .map(broken -> OpenedReplay.Failed.of(
                        RookReplayFailure.RECORDING_NOT_READABLE, text().broken(), "cause", broken));
    }

    private static String cause(IOException unreadable) {
        return unreadable.getMessage() != null ? unreadable.getMessage() : unreadable.toString();
    }

    private ReplayText text() {
        return config.current().messages().command().replay();
    }
}
