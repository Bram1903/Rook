/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage.leave;

import ac.rook.core.replay.viewer.stage.ViewerStage;
import ac.rook.core.replay.viewer.stage.ViewerStages;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;

// until the server starts to send its world again
public final class LeavingStage implements ViewerStage {

    private final ViewerStages stages;

    public LeavingStage(ViewerStages stages) {
        this.stages = stages;
    }

    @Override
    public void start() {
        stages.request().server().sendWorld();
    }

    @Override
    public void toClient(ClientboundPacket packet, ListenContext context) {
        if (packet instanceof Respawn) {
            stages.next(new ReturningStage(stages));
        } else {
            context.cancel();
        }
    }

    @Override
    public void toServer(ServerboundPacket packet, ListenContext context) {
        ViewerStage.stop(packet, context);
    }
}
