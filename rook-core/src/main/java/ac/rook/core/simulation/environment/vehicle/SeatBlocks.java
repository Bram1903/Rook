/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.push.block.PushOut;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.travel.air.FlyingSpeed;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import ac.rook.core.world.collision.inside.InsideBlocks;
import lombok.AccessLevel;
import lombok.Getter;

final class SeatBlocks {

    // LocalPlayer.aiStep of a rider, moveTowardsClosestSpace and its keys
    private static final double MAX_KEY_MOVE = PushOut.PUSH + FlyingSpeed.SPRINTING_AIR_SPEED;

    private final BlockCollisionQuery collisionQuery;
    private final PlayerSize size;

    @Getter(AccessLevel.PACKAGE)
    private final BubbleColumns columns = new BubbleColumns();

    @Getter(AccessLevel.PACKAGE)
    private final InsideBlocks inside = new InsideBlocks();

    private final Location corner = new Location();
    private final MutableBox rider = MutableBox.empty();
    private final MutableBox highest = MutableBox.empty();

    @Getter(AccessLevel.PACKAGE)
    private boolean fluid;

    @Getter(AccessLevel.PACKAGE)
    private boolean climbable;

    @Getter(AccessLevel.PACKAGE)
    private boolean besideBlock;

    public SeatBlocks(BlockCollisionQuery collisionQuery, PlayerSize size) {
        this.collisionQuery = collisionQuery;
        this.size = size;
    }

    void find(PossiblePosition seat) {
        size.largestBox(corner.position(seat.minX(), seat.minY(), seat.minZ()), rider);
        size.largestBox(corner.position(seat.maxX(), seat.maxY(), seat.maxZ()), highest);
        rider.minmax(highest).inflate(MAX_KEY_MOVE);
        fluid = collisionQuery.mayTouchFluid(rider);
        columns.clear();
        if (fluid) {
            collisionQuery.findBubbleColumns(rider, columns);
        }
        collisionQuery.findInside(rider, inside);
        climbable = collisionQuery.mayClimb(rider, inside);
        besideBlock = !collisionQuery.fits(rider).isTrue();
    }
}
