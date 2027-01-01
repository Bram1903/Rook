/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.hud;

import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.protocol.packet.ClientboundPacket;

import java.util.ArrayList;
import java.util.List;

// the recorded HUD on the viewer's client, on the thread of the connection
public final class ReplayHud {

    private final ViewerClient client;
    private final ServerHud server;
    private ShownHud shown = new ShownHud();
    private boolean on;

    public ReplayHud(ViewerClient client, ServerHud server) {
        this.client = client;
        this.server = server;
    }

    public void show(List<ClientboundPacket> hud) {
        List<ClientboundPacket> packets = new ArrayList<>(shown.removal(client.rookProtocol()));
        shown = new ShownHud();
        hud.stream().filter(shown::take).forEach(packets::add);
        server.cover();
        on = true;
        client.send(packets);
    }

    public void change(List<ClientboundPacket> changes) {
        client.send(changes.stream().filter(shown::take).toList());
    }

    public void hide() {
        if (on) {
            List<ClientboundPacket> packets = new ArrayList<>(shown.removal(client.rookProtocol()));
            packets.addAll(server.uncover());
            shown = new ShownHud();
            on = false;
            client.send(packets);
        }
    }
}
