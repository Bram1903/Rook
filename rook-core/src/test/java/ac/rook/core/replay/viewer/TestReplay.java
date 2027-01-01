/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.playback.seek.Keyframes;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.file.SavedRecording;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.join.SceneViewer;
import ac.rook.core.replay.scene.packet.ViewerEntityIds;
import ac.rook.core.replay.scene.shared.SharedReplay;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.viewer.control.Control;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

final class TestReplay {

    private static final Map<Control, Text> HOTBAR =
            Arrays.stream(Control.values()).collect(Collectors.toMap(each -> each, each -> Text.literal(each.name())));

    private TestReplay() {}

    static ShownReplay open(Path folder, RecordedConnection viewer, Consumer<RecordedConnection> play) {
        return share(folder, viewer, play).host();
    }

    static SharedReplay share(Path folder, RecordedConnection viewer, Consumer<RecordedConnection> play) {
        ProtocolUser user = viewer.player().user();
        Release release = user.protocol().newest();
        try {
            RecordedConnection recorded =
                    new RecordedConnection(Files.createTempDirectory(folder, "recorded"), release);
            recorded.loginIntoPlay(release);
            play.accept(recorded);
            recorded.close();
            RecordingSource source = SavedRecording.open(
                    recorded.file(),
                    new RecordingReader(new Codecs(Optional.empty())),
                    viewer.rook().codec());
            SceneViewer shownTo = new SceneViewer(new ViewerEntityIds(user.entityId()), user.data());
            SceneContext context = new SceneContext(viewer.rook(), source, shownTo, _ -> Optional.empty());
            Keyframes keyframes = Keyframes.read(source, viewer.rook().codec());
            return SharedReplay.open(
                            context,
                            keyframes,
                            keyframes.start(source.info().startNanos()).orElseThrow())
                    .orElseThrow();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    static ReplayRequest request(ShownReplay replay, ViewerServer server) {
        Exemption exemption =
                new Exemption(() -> "test", "watching", null, ExemptionScope.EVERY_CHECK, EnumSet.allOf(Exempt.class));
        return new ReplayRequest(replay, exemption, HOTBAR, server);
    }
}
