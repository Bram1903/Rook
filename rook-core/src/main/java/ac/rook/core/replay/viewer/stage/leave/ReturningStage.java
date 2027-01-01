/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage.leave;

import ac.rook.core.replay.viewer.stage.ViewerStage;
import ac.rook.core.replay.viewer.stage.ViewerStages;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;

// the client is where the replay had it until it accepts the server's teleport
final class ReturningStage implements ViewerStage {

    private static final int NONE = -1;

    private final ViewerStages stages;
    private int teleportId = NONE;

    ReturningStage(ViewerStages stages) {
        this.stages = stages;
    }

    @Override
    public void teleported(PlayerPosition packet, AfterContext context) {
        if (teleportId != NONE || context.cancelled()) {
            return;
        }
        teleportId = packet.id();
        // a vanilla client accepts it ahead of this pong
        stages.player().queueToPostPing(this::endWithoutResponse);
    }

    @Override
    public void toServer(ServerboundPacket packet, ListenContext context) {
        ViewerStage.stop(packet, context);
    }

    @Override
    public void acceptTeleportation(AcceptTeleportation packet, ListenContext context) {
        if (teleportId != NONE && packet.id() == teleportId) {
            stages.next(new AcceptedStage(stages, context.nanos()));
        }
    }

    private void endWithoutResponse() {
        if (stages.current() == this) {
            stages.end();
        }
    }
}
