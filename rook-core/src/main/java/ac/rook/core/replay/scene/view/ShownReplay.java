/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.view;

import ac.rook.core.replay.playback.Replay;
import ac.rook.core.replay.playback.ReplayStatus;
import ac.rook.core.replay.scene.camera.ViewerPath;
import ac.rook.core.replay.scene.status.PlayerStatus;
import ac.rook.core.replay.scene.status.PlayerStatusReader;

import java.util.concurrent.CompletableFuture;

public record ShownReplay(Replay replay, SceneView view, PlayerStatusReader statusReader, Runnable leave) {

    public CompletableFuture<PlayerStatus> playerStatus() {
        return replay.query(statusReader::read);
    }

    public CompletableFuture<Boolean> blocks(ViewerPath path) {
        return replay.query(_ -> view.blocks(path));
    }

    public ReplayStatus status() {
        return replay.status();
    }

    // on any thread
    public void stop() {
        leave.run();
    }
}
