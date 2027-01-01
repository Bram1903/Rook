/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;

public final class ColliderQuery {

    private static final double UNDER_BOAT = 0.001; // AbstractBoat.getGroundFriction
    private static final double INSIDE = 1.0E-7; // Entity.canFallAtLeast
    private static final double MIN_STEP = 1.0E-9;
    private static final int ROUNDINGS = 4;
    private static final double OVERLAPS = INSIDE + CollisionShapes.PRECISION; // Shapes.createIndexMerger
    private static final double BLOCK_BELOW = 1.0; // BlockCollisions, a shape taller than its block
    private static final double EDGE_STEP = 0.05; // Player.maybeBackOffFromEdge
    private static final double WALL_PART = 0.4; // LivingEntity.knockback of a plain hit
    private static final double MAX_WALL_PUSH = 4.0; // ClientboundSetEntityMotionPacket sends up to 3.9
    private static final int CEILING_HALVINGS = 10; // to a thousandth of the rise
    private static final Direction[] HORIZONTAL = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

    private final BoatGround boatGround = new BoatGround();
    private final PacketWorld world;
    private final CollisionShapes shapes = new CollisionShapes();
    private final MutableBox region = MutableBox.empty();
    private final MutableBox bounds = MutableBox.empty();
    private final MutableBox tried = MutableBox.empty();
    private final MutableBox free = MutableBox.empty();
    private final TriState[] edges = new TriState[Direction.values().length];
    private final MutableBox beside = MutableBox.empty();
    private double wallPush = WALL_PART; // as far as a push may have moved the player into a wall

    public ColliderQuery(PacketWorld world) {
        this.world = world;
    }

    public void cache(MovedBox box) {
        region.set(box.bounds());
        region.set(
                region.minX() - MovedBox.COLLIDER_GAP,
                region.minY() + INSIDE,
                region.minZ() - MovedBox.COLLIDER_GAP,
                region.maxX() + MovedBox.COLLIDER_GAP,
                region.maxY() + MovedBox.COLLIDER_GAP,
                region.maxZ() + MovedBox.COLLIDER_GAP);
        boolean cached = cacheWithin(CollisionShapes.SHAFT);
        if (!cached) {
            cacheWithin(0.0);
        }
        findFree(box);
    }

    // most ticks meet nothing above the feet, and then no side has to be looked up on its own
    private void findFree(MovedBox box) {
        free.set(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        if (!world.border().mayBeNear(box.last(), region) && collides(region).isFalse()) {
            free.set(region);
        }
    }

    public void clearCache() {
        world.query().clearCache();
        free.set(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    }

    private boolean isFree(MutableBox box) {
        return box.minX() >= free.minX()
                && box.maxX() <= free.maxX()
                && box.minZ() >= free.minZ()
                && box.maxZ() <= free.maxZ()
                && box.minY() >= free.minY()
                && box.maxY() <= free.maxY();
    }

    private boolean cacheWithin(double reach) {
        return world.query()
                .box(
                        region.minX() - reach,
                        region.minY() - BLOCK_BELOW,
                        region.minZ() - reach,
                        region.maxX() + reach,
                        region.maxY() + reach,
                        region.maxZ() + reach)
                .cache();
    }

    public void findSides(MovedBox box, BlockCollision into) {
        into.collides(Direction.UP, collides(box.above(region)));
        for (Direction side : HORIZONTAL) {
            into.collides(side, collidesAdjacent(side, box));
        }
    }

    public void findLowerCeiling(MovedBox box, double rise, BlockCollision into) {
        lower(bounds.set(box.bounds()), box.aboveHead()).deflate(INSIDE, 0.0, INSIDE);
        into.lowerCeilingAhead(collidesAbove(bounds, rise).canBeTrue() && lowerCeilingAhead(box, rise));
    }

    public void findHopCeiling(MovedBox box, double hop, BlockCollision into) {
        MutableBox start = box.last();
        tried.set(start).deflate(INSIDE, 0.0, INSIDE);
        double minTop = box.smallestLast().maxY();
        into.hopCeiling(collides(tried.minX(), minTop, tried.minZ(), tried.maxX(), start.maxY() + hop, tried.maxZ()));
    }

    private boolean lowerCeilingAhead(MovedBox box, double rise) {
        double below = 0.0;
        double minRise = rise;
        for (int half = 0; half < CEILING_HALVINGS; half++) {
            double middle = (below + minRise) / 2.0;
            if (collidesAbove(bounds, middle).canBeTrue()) {
                minRise = middle;
            } else {
                below = middle;
            }
        }
        lower(tried.set(box.last()), box.aboveHead()).deflate(SentPosition.THRESHOLD, 0.0, SentPosition.THRESHOLD);
        return collidesAbove(tried, minRise).canBeFalse();
    }

    private static MutableBox lower(MutableBox box, double by) {
        return box.set(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY() - by, box.maxZ());
    }

    private TriState collidesAbove(MutableBox box, double rise) {
        return collides(box.minX(), box.maxY(), box.minZ(), box.maxX(), box.maxY() + rise, box.maxZ());
    }

    // Entity.collide: a step up ends at the height of a collider anywhere along the move
    public void findStepUp(MovedBox box, BlockCollision into) {
        into.steppedUp(collides(box.steppedOver(into.riseAfterStep(), region)));
    }

    public void findPoses(MutableBox standing, MutableBox crouching, MutableBox swimming, PoseFits into) {
        TriState fitsStanding = fits(standing);
        TriState fitsCrouching = fitsStanding.isTrue() ? TriState.TRUE : fits(crouching);
        TriState fitsSwimming = fitsCrouching.isTrue() ? TriState.TRUE : fits(swimming);
        into.standing(fitsStanding).crouching(fitsCrouching).swimming(fitsSwimming);
    }

    // Player.maybeBackOffFromEdge shortens each direction alone from where the player stood, then both at once
    public void findEdges(MovedBox box, Span stepHeight, double push, boolean onGround, BlockCollision into) {
        wallPush = Math.max(push, WALL_PART);
        if (box.mayStartElsewhere()) {
            for (Direction side : HORIZONTAL) {
                into.edge(side, TriState.UNKNOWN);
            }
            return;
        }
        findEdges(box, stepHeight.max(), onGround, into);
        if (stepHeight.min() == stepHeight.max()) {
            return;
        }
        for (Direction side : HORIZONTAL) {
            edges[side.ordinal()] = into.edge(side);
        }
        findEdges(box, stepHeight.min(), onGround, into);
        for (Direction side : HORIZONTAL) {
            into.edge(side, TriState.oneOf(edges[side.ordinal()], into.edge(side)));
        }
    }

    private void findEdges(MovedBox box, double stepHeight, boolean onGround, BlockCollision into) {
        TriState ground = onGround
                ? TriState.TRUE
                : groundWithin(box.last(), stepHeight)
                        .or(world.border().collides(region))
                        .or(groundWidened(box.last(), stepHeight));
        for (Direction side : HORIZONTAL) {
            TriState onEveryStep = groundAlone(box, side, stepHeight)
                    .and(groundTogether(box, side, stepHeight))
                    .and(groundBehindWall(side, stepHeight, into));
            into.edge(side, ground.and(onEveryStep.not()));
        }
    }

    public TriState groundWithin(MutableBox box, double reach) {
        return collides(
                box.minX() + INSIDE,
                box.minY() - reach - INSIDE,
                box.minZ() + INSIDE,
                box.maxX() - INSIDE,
                box.minY(),
                box.maxZ() - INSIDE);
    }

    public TriState boatGround(MutableBox boat, Span friction) {
        region.set(
                boat.minX() + INSIDE,
                boat.minY() - UNDER_BOAT + INSIDE,
                boat.minZ() + INSIDE,
                boat.maxX() - INSIDE,
                boat.minY() - INSIDE,
                boat.maxZ() - INSIDE);
        return boatGround.find(world, region, friction);
    }

    // millions of blocks out, the steps between two doubles come near the precision of Shapes.collide
    public static double rounding(MutableBox box) {
        double step = Math.ulp(Math.max(Math.abs(box.minX()), Math.abs(box.minZ())));
        return step > MIN_STEP ? step * ROUNDINGS : 0.0;
    }

    // Shapes.collide lets no move end in a block
    public boolean entered(MovedBox box) {
        double rounding = rounding(box.smallestNow());
        region.set(box.smallestNow()).deflate(INSIDE + rounding);
        if (isFree(region) || BlockArea.tooLarge(region)) {
            return false;
        }
        box.includePutBack(tried.set(box.last())).deflate(INSIDE - rounding);
        return shapes.entered(world, tried, region)
                && world.moving().pistonNear(region).isFalse()
                && world.moving().shulkerLidMayFill(region).isFalse();
    }

    public TriState collidesOnServer(MutableBox box) {
        return shapes.collidesOnServer(world, box);
    }

    public TriState fits(MutableBox posed) {
        region.set(posed).deflate(INSIDE);
        if (isFree(region)) {
            return TriState.TRUE;
        }
        TriState fits = collides(region).or(world.border().collides(region)).not();
        // Shapes.joinIsNotEmpty leaves out an overlap this thin
        return fits.isFalse() && collides(region.deflate(INSIDE)).canBeFalse() ? TriState.UNKNOWN : fits;
    }

    private TriState collidesAdjacent(Direction side, MovedBox box) {
        MutableBox adjacent = box.adjacent(side, region);
        return isFree(adjacent)
                ? TriState.FALSE
                : collides(adjacent).or(world.border().mayBeAt(side, box.nearestFace(side), adjacent));
    }

    // up to 1.21.4 Player.canFallAtLeast tries the whole box, and one along a block may be in it by a rounding
    private TriState groundWidened(MutableBox box, double stepHeight) {
        return groundWithin(tried.set(box).inflate(2.0 * INSIDE), stepHeight).and(TriState.UNKNOWN);
    }

    private TriState groundAlone(MovedBox box, Direction side, double stepHeight) {
        MutableBox last = box.smallestLast();
        MutableBox now = box.smallestNow();
        if (side.axis() == Axis.X) {
            tried.set(now.minX(), last.minY(), last.minZ(), now.maxX(), last.maxY(), last.maxZ());
        } else {
            tried.set(last.minX(), last.minY(), now.minZ(), last.maxX(), last.maxY(), now.maxZ());
        }
        return groundOnEveryStep(side, stepHeight);
    }

    private TriState groundTogether(MovedBox box, Direction side, double stepHeight) {
        MutableBox last = box.smallestLast();
        MutableBox now = box.smallestNow();
        tried.set(now.minX(), last.minY(), now.minZ(), now.maxX(), last.maxY(), now.maxZ());
        if (side.axis() == Axis.X) {
            tried.deflate(0.0, 0.0, EDGE_STEP);
        } else {
            tried.deflate(EDGE_STEP, 0.0, 0.0);
        }
        return groundOnEveryStep(side, stepHeight);
    }

    // a wall stops the player behind the edge, so how far it meant to go that way is not in where it is
    private TriState groundBehindWall(Direction side, double stepHeight, BlockCollision into) {
        boolean alongX = side.axis() == Axis.X;
        TriState before = into.collides(alongX ? Direction.NORTH : Direction.WEST);
        TriState behind = into.collides(alongX ? Direction.SOUTH : Direction.EAST);
        if (before.isFalse() && behind.isFalse()) {
            return TriState.TRUE;
        }
        beside.set(tried);
        TriState ground = wallPush > MAX_WALL_PUSH ? TriState.UNKNOWN : TriState.TRUE;
        for (double in = 0.0; in < wallPush && ground.isTrue(); in += WALL_PART) {
            if (before.canBeTrue()) {
                ground = ground.and(groundIntoWall(side, -in, -in - WALL_PART, stepHeight));
            }
            if (behind.canBeTrue()) {
                ground = ground.and(groundIntoWall(side, in + WALL_PART, in, stepHeight));
            }
        }
        return ground.or(TriState.UNKNOWN);
    }

    private TriState groundIntoWall(Direction side, double min, double max, double stepHeight) {
        boolean alongX = side.axis() == Axis.X;
        tried.set(
                beside.minX() + (alongX ? 0.0 : min),
                beside.minY(),
                beside.minZ() + (alongX ? min : 0.0),
                beside.maxX() + (alongX ? 0.0 : max),
                beside.maxY(),
                beside.maxZ() + (alongX ? max : 0.0));
        return groundOnEveryStep(side, stepHeight);
    }

    // the last step may be shorter than the others, so only what is below all of its lengths keeps the player from the
    // edge
    private TriState groundOnEveryStep(Direction side, double stepHeight) {
        double minX = tried.minX() + OVERLAPS + Math.max(side.stepX(), 0) * EDGE_STEP;
        double maxX = tried.maxX() - OVERLAPS + Math.min(side.stepX(), 0) * EDGE_STEP;
        double minZ = tried.minZ() + OVERLAPS + Math.max(side.stepZ(), 0) * EDGE_STEP;
        double maxZ = tried.maxZ() - OVERLAPS + Math.min(side.stepZ(), 0) * EDGE_STEP;
        if (minX >= maxX || minZ >= maxZ) {
            return TriState.FALSE;
        }
        return collides(minX, tried.minY() - stepHeight - INSIDE, minZ, maxX, tried.minY(), maxZ)
                .or(world.border().collides(region));
    }

    private TriState collides(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return collides(region.set(minX, minY, minZ, maxX, maxY, maxZ));
    }

    TriState collides(MutableBox box) {
        if (isFree(box)) {
            return TriState.FALSE;
        }
        TriState blocks = shapes.collides(world, box);
        return blocks.or(world.moving().shulkerLidMayFill(box));
    }
}
