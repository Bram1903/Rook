/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.running;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.ClientboundContainerClose;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.user.pipeline.Position;

// closes a menu the server opened, such as a chest, which the player has to open at the server again. Never their own
// inventory: a client does not say when it opens that one again, so the checks would lose it until the next click
final class MenuClose {

    private final RookPlayer player;
    private final ClientboundContainerClose toClient;
    private final ServerboundContainerClose toServer;

    MenuClose(RookPlayer player, RookProtocol rookProtocol) {
        this.player = player;
        this.toClient = rookProtocol.packet(Play.Clientbound.CONTAINER_CLOSE);
        this.toServer = rookProtocol.packet(Play.Serverbound.CONTAINER_CLOSE);
    }

    // a client sends none back, so the server and the plugins get one as if the player had closed it
    void close() {
        OpenMenu open = player.inventory().menus().newest();
        if (open == null) {
            return;
        }
        toServer.containerId(open.containerId());
        toClient.containerId(open.containerId());
        player.user().send(toClient, Position.CLIENT);
        player.user().receive(toServer, Position.DEFAULT);
    }
}
