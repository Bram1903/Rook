/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.position;

import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;

public final class PlayerPositions {

    private final Positions positions;

    public PlayerPositions(Positions positions) {
        this.positions = positions;
    }

    public void applyTo(Tick tick) {
        SentPosition previous = positions.previous();
        SentPosition current = positions.current();
        if (current.teleported()) {
            applyTo(previous, tick.beforePrevious());
            if (previous.atAcceptedPosition()) {
                tick.beforePrevious().position(previous.acceptedX(), previous.acceptedY(), previous.acceptedZ());
            }
        } else {
            tick.beforePrevious().set(tick.previous());
        }
        applyTo(previous, tick.previous());
        tick.previous().position(positions.startX(), positions.startY(), positions.startZ());
        applyTo(current, tick.current());
        tick.positionSent(current.positionSent());
        if (tick.enteredBlock() && positions.startSent() && current.positionSent()) {
            positions.deniedMovement(tick.deniedMovement());
        } else {
            tick.deniedMovement().set(0.0, 0.0, 0.0);
        }
        tick.enteredBlock(false);
        tick.hitWall(positions.lastStatus().horizontalCollision());
    }

    // a player the client does not tick stays where a teleport put it, whatever it sent before that
    public void applyUnsent(Tick tick) {
        SentPosition current = positions.current();
        if (tick.removed().or(tick.otherCamera()).canBeTrue() && current.atAcceptedPosition()) {
            tick.current().position(current.acceptedX(), current.acceptedY(), current.acceptedZ());
        }
    }

    private static void applyTo(SentPosition sent, Location into) {
        into.position(sent.x(), sent.y(), sent.z())
                .yaw(sent.yaw())
                .pitch(sent.pitch())
                .onGround(sent.onGround())
                .horizontalCollision(sent.horizontalCollision());
    }
}
