/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.SceneChange;
import ac.rook.core.replay.scene.view.SceneOutput;
import ac.rook.core.replay.viewer.screen.SceneScreen;
import ac.rook.protocol.packet.ClientboundPacket;

import java.util.List;

// hands what the replay's thread shows to the thread of the connection, while the viewer still watches
final class WatchingOutput implements SceneOutput {

    private final WatchingStage watching;
    private final SceneScreen screen;

    WatchingOutput(WatchingStage watching, SceneScreen screen) {
        this.watching = watching;
        this.screen = screen;
    }

    @Override
    public boolean ready() {
        return screen.ready();
    }

    @Override
    public void show(Scene scene) {
        screen.expectScene();
        watching.execute(() -> watching.show(scene));
    }

    @Override
    public void change(SceneChange change) {
        screen.expectScene();
        watching.execute(() -> watching.change(change));
    }

    @Override
    public void play(List<ClientboundPacket> packets) {
        watching.execute(() -> watching.play(packets));
    }

    @Override
    public void showHud(List<ClientboundPacket> hud) {
        watching.execute(() -> watching.hud().show(hud));
    }

    @Override
    public void changeHud(List<ClientboundPacket> changes) {
        watching.execute(() -> watching.hud().change(changes));
    }

    @Override
    public void hideHud() {
        watching.execute(() -> watching.hud().hide());
    }

    @Override
    public void stop() {
        watching.execute(watching::leave);
    }
}
