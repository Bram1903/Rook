/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.interpolation.EntityInterpolation;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.interpolation.flight.Flight;
import ac.rook.core.entity.position.state.EnderDragonDeath;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.living.Mob;
import ac.rook.protocol.world.entity.data.field.living.MobFlag;
import org.jspecify.annotations.Nullable;

import java.util.Set;

final class BoundedMoves {

    private static final double STROKE = 2.0 * EntityPosition.PISTON_PUSH; // PistonMovingBlockEntity.tick, two of 0.5
    private static final double HIGHEST_STEP = 1.5; // Camel.createAttributes

    private final EntityInterpolation interpolation;
    private final EntityUpdates updates;
    private final TrackedDimensions dimensions;
    private final EntitySurroundings surroundings;
    private final boolean interpolates;
    private final boolean flies;
    private final boolean standsStill;
    private final boolean crystal;
    private final boolean modelled;
    private final boolean stopsWithoutAi;
    private final @Nullable EnderDragonDeath dragonDeath;
    private final boolean lidMayPush;
    private final double maxStep;
    private int strokes;

    BoundedMoves(
            EntityType type,
            PlayerContext player,
            EntityInterpolation interpolation,
            EntityUpdates updates,
            TrackedDimensions dimensions) {
        InterpolatedTypes types = player.interpolatedTypes();

        this.interpolation = interpolation;
        this.updates = updates;
        this.dimensions = dimensions;
        this.surroundings = player.surroundings();
        this.interpolates = types.interpolates(type);
        this.flies = Flight.flies(type);
        this.standsStill = InterpolatedTypes.standsStill(type);
        this.crystal = type.equals(EntityType.END_CRYSTAL);
        this.lidMayPush = types.lidMayPush(type);
        this.maxStep = types.living(type) ? HIGHEST_STEP : 0.0;
        this.modelled = types.modelled(type);
        this.stopsWithoutAi = types.stopsWithoutAi(type);
        this.dragonDeath = type.equals(EntityType.ENDER_DRAGON) ? new EnderDragonDeath() : null;
    }

    void widen(long tick) {
        if (interpolates && (!modelled || pistonMayPush())) {
            interpolation.moved(EntityPosition.PISTON_PUSH);
        }
        if (crystal && pistonMayPush()) {
            strokes = Math.max(strokes, 1);
            pushCrystal();
        }
        if (dragonDeath != null && dragonDeath.mayBeDying()) {
            interpolation.moved(dragonDeath.lift(tick));
        }
    }

    // the server never sends where a piston took a crystal, EntityType.END_CRYSTAL's updateInterval
    private void pushCrystal() {
        interpolation.moved(strokes * STROKE);
    }

    boolean movableByBlocks() {
        return interpolates || crystal || dragonDeath != null;
    }

    void pistonMoved(long tick) {
        if (crystal) {
            strokes = interpolation.atRest() ? 1 : strokes + 1;
            pushCrystal();
        }
        widen(tick);
    }

    // Entity.move, the server sends where it ended only later
    void pushedByLid(Box opened, @Nullable Direction facing, long tick) {
        if (!lidMayPush || !inFront(updates.bounds(), opened)) {
            return;
        }
        interpolation.advanceTo(tick);
        PossiblePosition standing = interpolation.position(new PossiblePosition());
        if (inFront(standing, opened)) {
            includePush(standing, opened, facing);
            interpolation.placeWithin(standing);
        }
    }

    private boolean inFront(PossiblePosition standing, Box opened) {
        return standing.intersects(opened, dimensions.sideways(), dimensions.below(), dimensions.above());
    }

    private void includePush(PossiblePosition standing, Box opened, @Nullable Direction facing) {
        double sideways = dimensions.sideways();
        double east = opened.maxX() + sideways;
        double west = opened.minX() - sideways;
        double up = opened.maxY() + dimensions.below();
        double down = opened.minY() - dimensions.above();
        double south = opened.maxZ() + sideways;
        double north = opened.minZ() - sideways;
        // Entity.collide steps up where it is pushed sideways, and the lid reaches none that stands above it
        double stepped = Math.max(standing.maxY(), Math.min(standing.maxY(), opened.maxY()) + maxStep);
        switch (facing) {
            case null -> standing.include(west, down, north).include(east, Math.max(up, stepped), south);
            case UP -> standing.include(standing.minX(), up, standing.minZ());
            case DOWN -> standing.include(standing.minX(), down, standing.minZ());
            case EAST -> standing.include(east, stepped, standing.minZ());
            case WEST -> standing.include(west, stepped, standing.minZ());
            case SOUTH -> standing.include(standing.minX(), stepped, south);
            case NORTH -> standing.include(standing.minX(), stepped, north);
        }
    }

    boolean intersects(AxisAlignedBox box, long tick) {
        double lift = dragonDeath != null ? dragonDeath.lift(tick) : 0.0;
        boolean intersectsNow = intersects(box, lift) && (!interpolation.tightenBounds() || intersects(box, lift));
        return intersectsNow || intersectedBefore(box, lift);
    }

    // LocalPlayer ticks before the entities around it, so it moves among them where their last tick left them
    private boolean intersectedBefore(AxisAlignedBox box, double lift) {
        return updates.lastIntersects(
                        box,
                        EntityPosition.PISTON_PUSH + dimensions.sideways(),
                        EntityPosition.PISTON_PUSH + dimensions.below(),
                        EntityPosition.PISTON_PUSH + dimensions.above() + lift)
                && !interpolation.atRestAllTick();
    }

    private boolean intersects(AxisAlignedBox box, double lift) {
        return updates.boundsIntersect(
                box,
                EntityPosition.PISTON_PUSH + dimensions.sideways(),
                EntityPosition.PISTON_PUSH + dimensions.below(),
                EntityPosition.PISTON_PUSH + dimensions.above() + lift);
    }

    boolean isClearOf(AxisAlignedBox box) {
        double sideways = EntityPosition.PISTON_PUSH + dimensions.sideways();
        double below = EntityPosition.PISTON_PUSH + dimensions.below();
        double above = EntityPosition.PISTON_PUSH + dimensions.above();
        return dragonDeath == null
                && !updates.lastIntersects(box, sideways, below, above)
                && updates.isClearOf(box, sideways, below, above);
    }

    boolean onlyBoundsKnown() {
        return !standsStill && !flies && (!interpolates || surroundings.chunkMayBeUnloaded(updates.bounds()));
    }

    boolean pistonMayPush() {
        return surroundings.anyPiston()
                && surroundings.pistonMayPush(updates.bounds(), dimensions)
                && (!interpolation.tightenBounds() || surroundings.pistonMayPush(updates.bounds(), dimensions));
    }

    void update(EntityData data, long tick) {
        updateNoAi(data);
        if (dragonDeath != null) {
            dragonDeath.update(data, tick);
        }
    }

    private void updateNoAi(EntityData data) {
        if (!stopsWithoutAi) {
            return;
        }
        Set<MobFlag> flags = data.get(Mob.MOB_FLAGS);
        if (flags != null) {
            interpolation.setNoAi(flags.contains(MobFlag.NO_AI));
        }
    }
}
