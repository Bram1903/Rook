/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.position;

import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.AcceptedTeleport;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;

public final class PlayerTeleport {

    private final Positions positions;
    private final Teleports teleports;

    public PlayerTeleport(Positions positions, Teleports teleports) {
        this.positions = positions;
        this.teleports = teleports;
    }

    public void applyTo(Tick tick) {
        SentPosition current = positions.current();
        tick.teleports().teleported(current.teleported());
        tick.teleports().wasTeleported(positions.previous().teleported());
        tick.teleports().positionPending(teleports.positionPending());
        tick.teleports().sent(teleports.sent());
        tick.teleports().landed(teleports.landedThisTick() ? teleports.landed() : null);
        applyAccepted(current, tick.teleports().accepted());
    }

    private static void applyAccepted(SentPosition current, AcceptedTeleport into) {
        into.motionKnown(current.teleportMotionKnown());
        Teleport teleport = current.teleport();
        if (teleport == null) {
            return;
        }
        Vector3d motion = teleport.motion();
        into.maxMotion(current.teleportMotion());
        into.motionX(motion.x()).motionY(motion.y()).motionZ(motion.z());
        into.addsToX(teleport.relative(Relative.DELTA_X))
                .addsToY(teleport.relative(Relative.DELTA_Y))
                .addsToZ(teleport.relative(Relative.DELTA_Z))
                .rotatesMotion(teleport.relative(Relative.ROTATE_DELTA))
                .knockbacksBefore(teleport.velocitiesBefore());
    }
}
