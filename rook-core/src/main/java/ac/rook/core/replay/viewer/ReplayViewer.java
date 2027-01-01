/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.viewer.stage.ViewerConnection;
import ac.rook.core.replay.viewer.stage.ViewerStages;
import ac.rook.protocol.user.ProtocolUser;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.Duration;
import java.util.UUID;
import java.util.function.Consumer;

// on any thread, but stages on that of the viewer's connection
public final class ReplayViewer {

    private final ViewerConnection connection;
    private final ReplayRequest request;

    @Getter(AccessLevel.PACKAGE)
    private final ViewerStages stages;

    ReplayViewer(ViewerConnection connection, ReplayRequest request, Consumer<ReplayViewer> ended) {
        this.connection = connection;
        this.request = request;
        this.stages = new ViewerStages(connection, request, () -> ended.accept(this));
    }

    public void leave() {
        execute(() -> stages.current().leave());
    }

    public void stopEntering() {
        execute(() -> stages.current().stopEntering());
    }

    public void switchView() {
        execute(() -> stages.current().switchView());
    }

    public void goToPlayer() {
        execute(() -> stages.current().goToPlayer());
    }

    public boolean asPlayer() {
        return stages.current().asPlayer();
    }

    public ShownReplay replay() {
        return request.replay();
    }

    public void seek(Duration to) {
        request.replay().replay().seekTo(to);
    }

    public boolean toggleHud() {
        return request.replay().view().hud().toggle();
    }

    public UUID uniqueId() {
        return user().uniqueId();
    }

    ProtocolUser user() {
        return connection.user();
    }

    // no task runs on the thread of a connection that closed
    void enter() {
        if (connection.player().disconnected()) {
            stages.abandon();
        } else {
            execute(stages::start);
        }
    }

    void abandon() {
        stages.abandon();
    }

    private void execute(Runnable task) {
        connection.rookProtocol().execute(user(), task);
    }
}
