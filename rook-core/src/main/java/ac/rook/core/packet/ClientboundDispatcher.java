/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet;

import ac.rook.core.packet.clientbound.ConnectionListeners;
import ac.rook.core.packet.clientbound.EntityListeners;
import ac.rook.core.packet.clientbound.InventoryListeners;
import ac.rook.core.packet.clientbound.PlayerListeners;
import ac.rook.core.packet.clientbound.WorldListeners;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.user.attachment.Attachment;

import java.util.List;

public final class ClientboundDispatcher implements ProtocolListeners {

    private final List<ProtocolListeners> groups;

    public ClientboundDispatcher(Attachment<RookPlayer> players) {
        this.groups = List.of(
                new ConnectionListeners(players),
                new PlayerListeners(players),
                new EntityListeners(players),
                new WorldListeners(players),
                new InventoryListeners(players));
    }

    @Override
    public void register(ListenerRegistry listeners) {
        groups.forEach(group -> group.register(listeners));
    }
}
