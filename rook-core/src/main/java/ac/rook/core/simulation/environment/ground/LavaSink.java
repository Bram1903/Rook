/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.ground.GroundQuery;
import ac.rook.core.world.collision.shape.CollisionShapes;
import lombok.RequiredArgsConstructor;

// LivingEntity.jumpInLiquid takes the sink that lava slows to into a fall that Shapes.collide stops at any collider
@RequiredArgsConstructor
final class LavaSink {

    private final GroundQuery query;
    private final SimulationResult last;
    private final MutableBox path = MutableBox.empty();

    TriState mayStop(MutableBox start, MutableBox end) {
        if (Math.abs(end.minY() - start.minY()) >= CollisionShapes.PRECISION || !maySink()) {
            return TriState.FALSE;
        }
        path.set(start).minmax(end).inflate(SentPosition.THRESHOLD);
        return query.mayTouchLava(path) ? query.mayCollide(start, path).and(TriState.UNKNOWN) : TriState.FALSE;
    }

    private boolean maySink() {
        PossibleVelocities velocities = last.next();
        for (int index = 0; index < velocities.count(); index++) {
            if (velocities.area(index).y().distanceTo(-Jump.SWIM_UP) < CollisionShapes.PRECISION) {
                return true;
            }
        }
        return velocities.isEmpty();
    }
}
