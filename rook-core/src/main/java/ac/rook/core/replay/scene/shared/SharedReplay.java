/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.shared;

import ac.rook.core.replay.playback.Replay;
import ac.rook.core.replay.playback.alert.RecordedAlerts;
import ac.rook.core.replay.playback.seek.Keyframes;
import ac.rook.core.replay.playback.seek.Playback;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.join.SceneJoin;
import ac.rook.core.replay.scene.join.SceneViewer;
import ac.rook.core.replay.scene.status.PlayerStatusReader;
import ac.rook.core.replay.scene.view.SceneView;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.protocol.user.ProtocolUser;
import lombok.Getter;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class SharedReplay {

    private static final long MAX_JOIN_SECONDS = 5;

    private final SceneContext context;
    private final Replay replay;
    private final SharedView view;

    @Getter
    private final ShownReplay host;

    private SharedReplay(SceneContext context, Replay replay, SceneView hostView, SharedView view) {
        this.context = context;
        this.replay = replay;
        this.view = view;
        this.host = new ShownReplay(replay, hostView, new PlayerStatusReader(context), replay::stop);
    }

    public static Optional<SharedReplay> open(SceneContext context, Keyframes keyframes, Playback playback)
            throws IOException {
        RecordedAlerts alerts = RecordedAlerts.read(context.source());
        return SceneView.open(context, playback.world()).map(hostView -> {
            SharedView view = new SharedView(hostView);
            return new SharedReplay(context, new Replay(keyframes, alerts, playback, view), hostView, view);
        });
    }

    public RecordingSource source() {
        return context.source();
    }

    // from where the replay is, and empty where the client of the guest cannot show it. Fails where the replay ended
    public CompletableFuture<Optional<ShownReplay>> join(SceneJoin join, ProtocolUser guest) {
        return replay.query(playback -> {
                    Optional<SceneViewer> viewer = join.viewer(playback.world(), guest);
                    return viewer.isPresent()
                            ? join(context.of(viewer.get()), playback)
                            : Optional.<ShownReplay>empty();
                })
                .orTimeout(MAX_JOIN_SECONDS, TimeUnit.SECONDS);
    }

    // on the thread that opened it, until the host leaves
    public void run() throws IOException, InterruptedException {
        replay.run();
    }

    // on any thread
    public void stop() {
        replay.stop();
    }

    public boolean stopped() {
        return replay.stopped();
    }

    private Optional<ShownReplay> join(SceneContext guest, Playback playback) throws IOException {
        return SceneView.open(guest, playback.world())
                .map(guestView ->
                        new ShownReplay(replay, guestView, new PlayerStatusReader(guest), view.add(guestView)::stop));
    }
}
