/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.state;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import org.jspecify.annotations.Nullable;

public final class Sleeping {

    private static final double BLOCK_CENTER = 0.5;
    private static final double BED_HEIGHT = 0.6875; // LivingEntity.setPosToBed before 26.3
    private static final double ADJUST_HEIGHT = 0.125; // LivingEntity.setPosToBed from 26.3, adjustHeight
    private static final double MIN_BED_HEIGHT = 0.25 + ADJUST_HEIGHT; // StrawBedBlock, its foot
    private static final double STAND_UP_SIDEWAYS = 2.0; // BedBlock.findStandUpPosition
    private static final double STAND_UP_BELOW = 2.0; // DismountHelper, a floor in the cell below
    private static final double STAND_UP_ABOVE = 1.1; // BedBlock.findStandUpPosition, above the bed's cell

    public static final double STAND_UP_HEIGHT = STAND_UP_BELOW + STAND_UP_ABOVE;

    private final PlayerContext context;
    private final PacketWorld world;
    private final boolean bedShapeSleepHeight;
    private @Nullable BlockPosition ownSleepingPos;

    public Sleeping(PlayerContext context, PacketWorld world, Protocol protocol) {
        this.context = context;
        this.world = world;
        this.bedShapeSleepHeight = protocol.isAtLeast(Release.V26_3);
    }

    public void update(TrackedEntity entity, EntityData data) {
        if (!data.has(LivingEntity.SLEEPING_POSITION)) {
            return;
        }
        BlockPosition bed = data.get(LivingEntity.SLEEPING_POSITION);
        entity.position().sleepingPos(bed);
        if (bed != null) {
            setPosToBed(entity, bed);
        }
    }

    private void setPosToBed(TrackedEntity entity, BlockPosition bed) {
        if (!bedShapeSleepHeight) {
            update(entity, above(bed, bed.y() + BED_HEIGHT), false);
            return;
        }
        PossibleBlock block = world.block(bed.x(), bed.y(), bed.z());
        if (block instanceof PossibleBlock.Certain(BlockState state)) {
            setPosToKnownBed(entity, bed, state);
        } else {
            update(entity, aboveAnyBed(bed), true);
        }
    }

    private void update(TrackedEntity entity, Box destination, boolean mayStay) {
        entity.position().update(new EntityUpdate.SetPos(destination, mayStay, context.ping(), context.tick()));
    }

    private void setPosToKnownBed(TrackedEntity entity, BlockPosition bed, BlockState state) {
        Shape shape = state.outlineShape();
        boolean isBed = state.has(BlockProperty.OCCUPIED) && shape != null && !shape.isEmpty();
        if (isBed) {
            update(entity, above(bed, bed.y() + sleepHeight(shape) + ADJUST_HEIGHT), false);
        }
    }

    public void updatePlayer(EntityData data) {
        if (data.has(LivingEntity.SLEEPING_POSITION)) {
            ownSleepingPos = data.get(LivingEntity.SLEEPING_POSITION);
        }
    }

    public void stopSleeping(TrackedEntity entity) {
        BlockPosition bed = entity.position().sleepingPos();
        entity.position().sleepingPos(null);
        entity.dimensions().pose(Pose.STANDING);
        if (bed == null) {
            return;
        }
        setBedUnoccupied(bed);
        update(entity, findStandUpPosition(bed), true);
    }

    private void setBedUnoccupied(BlockPosition bed) {
        world.leaveBed(bed.x(), bed.y(), bed.z());
    }

    public void stopSleepingOwn() {
        if (ownSleepingPos != null) {
            setBedUnoccupied(ownSleepingPos);
            ownSleepingPos = null;
        }
    }

    public void died(TrackedEntity entity) {
        if (entity.position().sleepingPos() != null) {
            stopSleeping(entity);
        }
    }

    private static Box above(BlockPosition bed, double y) {
        double x = bed.x() + BLOCK_CENTER;
        double z = bed.z() + BLOCK_CENTER;
        return new Box(x, y, z, x, y, z);
    }

    private static double sleepHeight(Shape shape) {
        double top = Double.NEGATIVE_INFINITY;
        for (Box box : shape.boxes()) {
            top = Math.max(top, box.maxY());
        }
        return top;
    }

    private static Box aboveAnyBed(BlockPosition bed) {
        double x = bed.x() + BLOCK_CENTER;
        double z = bed.z() + BLOCK_CENTER;
        return new Box(x, bed.y() + MIN_BED_HEIGHT, z, x, bed.y() + BED_HEIGHT, z);
    }

    public static Box findStandUpPosition(BlockPosition bed) {
        double x = bed.x() + BLOCK_CENTER;
        double z = bed.z() + BLOCK_CENTER;
        return new Box(
                x - STAND_UP_SIDEWAYS,
                bed.y() - STAND_UP_BELOW,
                z - STAND_UP_SIDEWAYS,
                x + STAND_UP_SIDEWAYS,
                bed.y() + STAND_UP_ABOVE,
                z + STAND_UP_SIDEWAYS);
    }
}
