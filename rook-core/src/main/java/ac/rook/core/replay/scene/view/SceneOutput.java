/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.view;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.SceneChange;
import ac.rook.protocol.packet.ClientboundPacket;

import java.io.IOException;
import java.util.List;

// on the replay's thread
public interface SceneOutput {

    boolean ready();

    void show(Scene scene) throws IOException;

    void change(SceneChange change) throws IOException;

    void play(List<ClientboundPacket> packets) throws IOException;

    // in place of the server's, and of what was shown of it
    void showHud(List<ClientboundPacket> hud) throws IOException;

    void changeHud(List<ClientboundPacket> changes) throws IOException;

    void hideHud();

    void stop();
}
