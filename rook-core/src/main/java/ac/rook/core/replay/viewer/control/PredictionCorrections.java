/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.control;

import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockChangedAck;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;

import java.util.List;

// what the client predicted, which no server corrects while they watch
public final class PredictionCorrections {

    private final ViewerClient client;
    private final Hotbar hotbar;

    public PredictionCorrections(ViewerClient client, Hotbar hotbar) {
        this.client = client;
        this.hotbar = hotbar;
    }

    public void onPacket(ServerboundPacket packet) {
        switch (packet) {
            case UseItemOn use -> client.send(acknowledge(use.sequence()));
            case PlayerAction action -> client.send(List.of(acknowledge(action.sequence()), hotbar.items()));
            case ContainerClick _ -> client.send(hotbar.items());
            default -> {}
        }
    }

    private BlockChangedAck acknowledge(int sequence) {
        BlockChangedAck ack = client.packet(Play.Clientbound.BLOCK_CHANGED_ACK);
        ack.sequence(sequence);
        return ack;
    }
}
