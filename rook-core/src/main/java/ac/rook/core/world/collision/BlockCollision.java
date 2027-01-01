/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.climb.ClimbableBlocks;
import ac.rook.core.world.collision.fluid.FluidRows;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import ac.rook.core.world.collision.fluid.flow.FluidContact;
import ac.rook.core.world.collision.ground.GroundFactors;
import ac.rook.core.world.collision.inside.InsideBlocks;
import ac.rook.core.world.collision.shape.PoseFits;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

@Getter
@Setter
public final class BlockCollision {

    private final Fluids fluids = new Fluids();
    private final BubbleColumns bubbleColumns = new BubbleColumns();
    private final FluidRows fluidRows = new FluidRows();
    private final InsideBlocks inside = new InsideBlocks();
    private final InsideBlocks previousInside = new InsideBlocks();
    private final ClimbableBlocks climbable = new ClimbableBlocks();
    private final GroundFactors ground = new GroundFactors();
    private final PoseFits poses = new PoseFits();
    private final Displacement pushed = new Displacement();
    private final Displacement putBack = new Displacement();
    private final RiseStop riseStopOverX = new RiseStop(Axis.X);
    private final RiseStop riseStopOverZ = new RiseStop(Axis.Z);
    private final Set<Direction> pushOutSides = EnumSet.noneOf(Direction.class);

    @Getter(AccessLevel.NONE)
    private final TriState[] collides = new TriState[Direction.values().length];

    @Getter(AccessLevel.NONE)
    private final TriState[] edges = new TriState[Direction.values().length];

    private final Fluids fluidsOnHop = new Fluids();
    private Fluids fluidsAfter = new Fluids();
    private Fluids fluidsEntered = new Fluids();
    private TriState wasInWater = TriState.FALSE;
    private TriState fluidAbove = TriState.FALSE;
    private TriState lavaAtFeet = TriState.FALSE;
    private TriState waterAtFeet = TriState.FALSE;
    private TriState lavaAtTickEnd = TriState.FALSE;
    private int geysers;
    private boolean pushedBySlime;
    private TriState hopCeiling = TriState.FALSE;
    private boolean lowerCeilingAhead;
    private double ceilingSearch;
    private TriState steppedUp = TriState.FALSE;
    private double riseAfterStep;
    private double secondStep; // in the one move of a mount that holds two
    private TriState landedBeforeStep = TriState.FALSE;
    private TriState landedBeforePush = TriState.FALSE;
    private boolean entered; // a block that no move of vanilla ends in

    public BlockCollision() {
        Arrays.fill(collides, TriState.FALSE);
        clearEdges();
    }

    public FluidContact water() {
        return fluids.water();
    }

    public FluidContact lava() {
        return fluids.lava();
    }

    public void nextFluids() {
        wasInWater = water().touches();
        Fluids entered = fluidsAfter;
        fluidsAfter = fluidsEntered;
        fluidsEntered = entered;
        fluidsAfter.clear();
        fluids.clear();
        fluidsOnHop.clear();
    }

    // Entity.checkInsideBlocks, no block does anything to a dead player
    public void playerDead(TriState dead) {
        inside.playerDead(dead);
        bubbleColumns.playerDead(dead);
    }

    public void clearRiseStops() {
        riseStopOverX.clear();
        riseStopOverZ.clear();
    }

    public void clearEdges() {
        Arrays.fill(edges, TriState.FALSE);
    }

    // ClientPacketListener.handleRespawn, a new player keeps nothing of the blocks the last one was in
    public void newPlayer() {
        clear();
        previousInside.clear();
        wasInWater = TriState.FALSE;
    }

    public void clear() {
        nextFluids();
        fluidAbove = TriState.FALSE;
        lavaAtFeet = TriState.FALSE;
        waterAtFeet = TriState.FALSE;
        lavaAtTickEnd = TriState.FALSE;
        clearBlocks();
    }

    // Player.tick, noPhysics
    public void clearBlocks() {
        bubbleColumns.clear();
        climbable.clear();
        ground.clear();
        poses.setAll(TriState.TRUE);
        previousInside.set(inside);
        inside.clear();
        geysers = 0;
        pushed.clear();
        pushedBySlime = false;
        putBack.clear();
        pushOutSides.clear();
        hopCeiling = TriState.FALSE;
        lowerCeilingAhead = false;
        clearRiseStops();
        ceilingSearch = 0.0;
        steppedUp = TriState.FALSE;
        riseAfterStep = 0.0;
        secondStep = 0.0;
        landedBeforeStep = TriState.FALSE;
        landedBeforePush = TriState.FALSE;
        entered = false;
        Arrays.fill(collides, TriState.FALSE);
        clearEdges();
    }

    public TriState fluidDeeperThan(Span threshold) {
        FluidContact water = water();
        FluidContact lava = lava();
        boolean inWater = water.touches().canBeTrue();
        boolean inLava = lava.touches().canBeTrue();
        if (!inWater && !inLava) {
            return TriState.FALSE;
        }
        double min = Math.min(
                inWater ? water.height().min() : Double.POSITIVE_INFINITY,
                inLava ? lava.height().min() : Double.POSITIVE_INFINITY);
        double max = Math.max(
                inWater ? water.height().max() : 0.0, inLava ? lava.height().max() : 0.0);
        if (min > threshold.max()) {
            return TriState.TRUE;
        }
        return max > threshold.min() ? TriState.UNKNOWN : TriState.FALSE;
    }

    public TriState lavaDeeperAfterMove(Span threshold) {
        FluidContact lava = fluidsAfter.lava();
        if (!lava.touches().canBeTrue() || lava.height().max() <= threshold.min()) {
            return TriState.FALSE;
        }
        return lava.height().min() > threshold.max() ? TriState.TRUE : TriState.UNKNOWN;
    }

    public TriState collides(Direction side) {
        return collides[side.ordinal()];
    }

    public BlockCollision collides(Direction side, TriState collides) {
        this.collides[side.ordinal()] = collides;
        return this;
    }

    public boolean mayHitWall() {
        return collides(Direction.EAST).canBeTrue()
                || collides(Direction.WEST).canBeTrue()
                || collides(Direction.SOUTH).canBeTrue()
                || collides(Direction.NORTH).canBeTrue();
    }

    public TriState edge(Direction side) {
        return edges[side.ordinal()];
    }

    public BlockCollision edge(Direction side, TriState edge) {
        edges[side.ordinal()] = edge;
        return this;
    }
}
