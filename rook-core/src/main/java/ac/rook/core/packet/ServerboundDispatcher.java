/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet;

import ac.rook.core.packet.serverbound.BlockListeners;
import ac.rook.core.packet.serverbound.CombatListeners;
import ac.rook.core.packet.serverbound.ConnectionListeners;
import ac.rook.core.packet.serverbound.InventoryListeners;
import ac.rook.core.packet.serverbound.MovementListeners;
import ac.rook.core.packet.serverbound.TickEndListeners;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.user.attachment.Attachment;

import java.util.List;

public final class ServerboundDispatcher implements ProtocolListeners {

    private final List<ProtocolListeners> groups;

    public ServerboundDispatcher(Attachment<RookPlayer> players) {
        this.groups = List.of(
                new ConnectionListeners(players),
                new MovementListeners(players),
                new CombatListeners(players),
                new BlockListeners(players),
                new InventoryListeners(players),
                new TickEndListeners(players));
    }

    @Override
    public void register(ListenerRegistry listeners) {
        groups.forEach(group -> group.register(listeners));
    }
}
