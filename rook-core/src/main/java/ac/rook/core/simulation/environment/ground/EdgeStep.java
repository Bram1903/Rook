/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.collision.ground.GroundQuery;
import ac.rook.core.world.collision.step.StepHeights;
import lombok.AccessLevel;
import lombok.Getter;

// Entity.collide steps up to any edge of a collider near the move, also where nothing is under the end
final class EdgeStep {

    private static final double FALL = 0.08; // LivingEntity.travel, the gravity of a tick on the ground

    private final StepHeights stepHeights;
    private final GroundQuery query;
    private final MutableBox path = MutableBox.empty();

    @Getter(AccessLevel.PACKAGE)
    private boolean inAir;

    @Getter(AccessLevel.PACKAGE)
    private boolean roseIntoAir;

    EdgeStep(StepHeights stepHeights, GroundQuery query) {
        this.stepHeights = stepHeights;
        this.query = query;
    }

    void clear() {
        inAir = false;
        roseIntoAir = false;
    }

    // only from real ground, and only one that stopped a fall is jumped off, or a step would raise every jump beside an
    // edge
    boolean ends(MutableBox start, MutableBox end, double stepHeight) {
        double feet = end.minY();
        double rise = feet - start.minY();
        path.set(start).minmax(end);
        inAir = rise >= -SentPosition.THRESHOLD
                && rise <= stepHeight + SentPosition.THRESHOLD
                && stepHeights.mayHave(feet, feet, path)
                && (rise > SentPosition.THRESHOLD || mayStopFall(start, feet));
        roseIntoAir = inAir && rise > SentPosition.THRESHOLD;
        return inAir;
    }

    // what stands beside a fall is stepped on as well, which may end at the height the fall began
    private boolean mayStopFall(MutableBox start, double feet) {
        path.set(path.minX(), feet - FALL, path.minZ(), path.maxX(), feet, path.maxZ());
        return query.mayCollide(start, path).canBeTrue();
    }
}
