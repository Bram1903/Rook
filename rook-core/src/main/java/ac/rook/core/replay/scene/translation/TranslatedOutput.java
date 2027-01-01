/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.translation;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.SceneChange;
import ac.rook.core.replay.scene.view.SceneOutput;
import ac.rook.protocol.packet.ClientboundPacket;

import java.io.IOException;
import java.util.List;

final class TranslatedOutput implements SceneOutput {

    private final TranslatedScenes scenes;
    private final TranslatedPackets packets;
    private final SceneOutput output;

    TranslatedOutput(TranslatedScenes scenes, TranslatedPackets packets, SceneOutput output) {
        this.scenes = scenes;
        this.packets = packets;
        this.output = output;
    }

    @Override
    public boolean ready() {
        return output.ready();
    }

    @Override
    public void show(Scene scene) throws IOException {
        output.show(scenes.translate(scene));
    }

    @Override
    public void change(SceneChange change) throws IOException {
        output.change(scenes.translate(change));
    }

    @Override
    public void play(List<ClientboundPacket> played) throws IOException {
        output.play(packets.of(played));
    }

    @Override
    public void showHud(List<ClientboundPacket> hud) throws IOException {
        output.showHud(packets.of(hud));
    }

    @Override
    public void changeHud(List<ClientboundPacket> changes) throws IOException {
        output.changeHud(packets.of(changes));
    }

    @Override
    public void hideHud() {
        output.hideHud();
    }

    @Override
    public void stop() {
        output.stop();
    }
}
