/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage;

import ac.rook.core.player.RookPlayer;

// waits for a moment in which nothing of the server is on its way to the client
final class EnteringStage implements ViewerStage {

    private final ViewerStages stages;

    EnteringStage(ViewerStages stages) {
        this.stages = stages;
    }

    // at the end of a tick no packet of it is still queued
    @Override
    public void start() {
        stages.player().queueToTickEnd(1, this::enter);
    }

    @Override
    public void leave() {
        stages.end();
    }

    @Override
    public void stopEntering() {
        stages.request().server().notEntered();
        stages.end();
    }

    private void enter() {
        if (stages.current() != this) {
            return;
        }
        if (pending()) {
            start();
            return;
        }
        stages.enter();
    }

    private boolean pending() {
        RookPlayer player = stages.player();
        return player.user().bundleOpen()
                || player.teleports().pending()
                || player.connectionLimits().pausedConnection().paused();
    }
}
