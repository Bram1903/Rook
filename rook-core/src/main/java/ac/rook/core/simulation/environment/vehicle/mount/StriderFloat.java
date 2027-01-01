/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle.mount;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

// Strider.floatStrider, of one that nobody or somebody else rode for a while
public final class StriderFloat {

    private static final long MAX_TICKS = 10;
    private static final double MAX_MOVE = 1.0; // in a tick
    private static final double MAX_SIZE = 2.0;

    private final BlockCollisionQuery collisionQuery;
    private final Location leftAt = new Location();
    private final MutableBox passed = MutableBox.empty();
    private @Nullable TrackedEntity left;
    private long leftIn;

    public StriderFloat(BlockCollisionQuery collisionQuery) {
        this.collisionQuery = collisionQuery;
    }

    public void left(TrackedEntity vehicle, Location at, long tick) {
        left = vehicle;
        leftAt.set(at);
        leftIn = tick;
    }

    public boolean mounted(TrackedEntity vehicle, long tick) {
        boolean floated = EntityType.STRIDER.equals(vehicle.type()) && mayHaveFloated(vehicle, tick);
        if (floated) {
            vehicle.position().ridden().uncontrolledMotion().mayHaveFloated();
        }
        return floated;
    }

    private boolean mayHaveFloated(TrackedEntity vehicle, long tick) {
        long ticks = tick - leftIn;
        if (vehicle != left || ticks > MAX_TICKS) {
            return true;
        }
        PossiblePosition at = vehicle.position().ridden().driven().mount().within();
        passed.set(
                Math.min(at.minX(), leftAt.x()),
                Math.min(at.minY(), leftAt.y()),
                Math.min(at.minZ(), leftAt.z()),
                Math.max(at.maxX(), leftAt.x()),
                Math.max(at.maxY(), leftAt.y()),
                Math.max(at.maxZ(), leftAt.z()));
        double reach = MAX_SIZE + ticks * MAX_MOVE;
        return collisionQuery.mayTouchFluid(passed.inflate(reach, reach, reach));
    }
}
