/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage.leave;

import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.replay.viewer.stage.ViewerStage;
import ac.rook.core.replay.viewer.stage.ViewerStages;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.type.PacketTypes;

import java.util.concurrent.TimeUnit;

// the rest of the tick in which the client accepted the server's teleport
final class AcceptedStage implements ViewerStage {

    private static final PacketTypes<ServerboundPacket> ACTIONS =
            PacketTypes.of(PacketGroups.ACTIONS, Play.Serverbound.CONTAINER_CLICK);
    // the position of the accept and the one of the tick it is in
    private static final int MAX_MOVES = 2;
    // DeltaTracker.Timer runs at most ten ticks a frame
    private static final long MAX_FRAME_NANOS = TimeUnit.MILLISECONDS.toNanos(500);

    private final ViewerStages stages;
    private final long acceptedNanos;
    private int moves;

    AcceptedStage(ViewerStages stages, long acceptedNanos) {
        this.stages = stages;
        this.acceptedNanos = acceptedNanos;
    }

    // no key is read behind the screen of a loading world, so an action is none of a vanilla client
    @Override
    public void toServer(ServerboundPacket packet, ListenContext context) {
        if (ACTIONS.contains(packet.type())) {
            context.cancel();
        } else if (packet instanceof MovePlayer && ++moves > MAX_MOVES) {
            stages.end();
        }
    }

    @Override
    public void tickEnd() {
        stages.end();
    }

    @Override
    public void pong(ListenContext context) {
        if (context.nanos() - acceptedNanos > MAX_FRAME_NANOS) {
            stages.end();
        }
    }
}
