/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.border;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

import java.util.List;

public final class WorldBorder {

    private static final double CLAMP_ROOM = 2.0E-5; // WorldBorder.clampVec3ToBound, 1.0E-5 and a cursor in floats
    private static final double MAX_LOOK = 128.0; // past the farthest AttackRange
    private static final long OUTDATED = -1;
    private static final List<Direction> SIDES =
            List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);

    private final TickRate rate;
    private final SplitState<BorderExtent> extent;
    private final MutableBox inner = MutableBox.empty(); // that every extent the client may have leaves free
    private long innerChanges = OUTDATED;

    public WorldBorder(Transactions transactions, TickRate rate) {
        this.rate = rate;
        this.extent = transactions.splitState(BorderExtent.DEFAULT);
    }

    BorderExtent newest() {
        return extent.newest();
    }

    void set(BorderExtent next) {
        extent.set(next);
    }

    // the first extent is the one the client certainly has or had
    public void tickEnd(long nanos) {
        long interval = rate.mayBeFrozen() ? 0L : Math.min(rate.minInterval(), TickRate.DEFAULT_INTERVAL);
        for (int index = 0; index < extent.possibleCount(); index++) {
            BorderSize size = extent.possible(index).size();
            if (size.moves()) {
                size.tickEnd(nanos, index == 0 ? interval : 0L);
                innerChanges = OUTDATED;
            }
        }
    }

    // where nearly everyone is, so that it takes no more than this
    private boolean wellWithin(double minX, double minZ, double maxX, double maxZ, double reach) {
        if (innerChanges != extent.changes()) {
            innerChanges = extent.changes();
            updateInner();
        }
        return minX - reach > inner.minX()
                && minZ - reach > inner.minZ()
                && maxX + reach < inner.maxX()
                && maxZ + reach < inner.maxZ();
    }

    private boolean wellWithin(AxisAlignedBox box, double reach) {
        return wellWithin(box.minX(), box.minZ(), box.maxX(), box.maxZ(), reach);
    }

    private void updateInner() {
        double all = Double.POSITIVE_INFINITY;
        inner.set(-all, -all, -all, all, all, all);
        for (int index = 0; index < extent.possibleCount(); index++) {
            BorderExtent possible = extent.possible(index);
            inner.set(
                    Math.max(inner.minX(), possible.edge(Direction.WEST, false)),
                    -all,
                    Math.max(inner.minZ(), possible.edge(Direction.NORTH, false)),
                    Math.min(inner.maxX(), possible.edge(Direction.EAST, false)),
                    all,
                    Math.min(inner.maxZ(), possible.edge(Direction.SOUTH, false)));
        }
    }

    // of a box that starts at the coordinate. Past a corner everything is filled, and Shapes.collide stops at the line
    // on the way back in too
    public TriState mayBeAt(Direction side, double coordinate, AxisAlignedBox adjacent) {
        double reach = side.axis() == Axis.X ? adjacent.maxX() - adjacent.minX() : adjacent.maxZ() - adjacent.minZ();
        if (wellWithin(adjacent, reach)) {
            return TriState.FALSE;
        }
        for (int index = 0; index < extent.possibleCount(); index++) {
            BorderExtent possible = extent.possible(index);
            if (possible.mayHaveLineAt(side, coordinate, reach)
                    || possible.mayEndAt(side, adjacent)
                            && possible.mayHaveLineAt(side.opposite(), coordinate, reach)) {
                return TriState.UNKNOWN;
            }
        }
        return TriState.FALSE;
    }

    // WorldBorder.isInsideCloseToBorder, from where the entity stands ahead of its move
    public boolean mayBeNear(AxisAlignedBox start, AxisAlignedBox path) {
        double reach = 2.0 * Math.max(1.0, Math.max(path.maxX() - path.minX(), path.maxZ() - path.minZ()));
        if (wellWithin(start, reach)) {
            return false;
        }
        double x = start.centerX();
        double z = start.centerZ();
        return mayHaveEdgeAt(Direction.WEST, x, reach)
                || mayHaveEdgeAt(Direction.EAST, x, reach)
                || mayHaveEdgeAt(Direction.NORTH, z, reach)
                || mayHaveEdgeAt(Direction.SOUTH, z, reach);
    }

    public boolean mayBeWithin(double x, double z, double reach) {
        return !wellWithin(x, z, x, z, reach);
    }

    // of an entity in the middle of the box
    public TriState collides(AxisAlignedBox box) {
        if (wellWithin(box, 0.0)) {
            return TriState.FALSE;
        }
        double x = box.centerX();
        double z = box.centerZ();
        boolean certainlyCollides = true;
        boolean mayCollide = false;
        for (int index = 0; index < extent.possibleCount(); index++) {
            BorderExtent possible = extent.possible(index);
            certainlyCollides &= possible.collides(box, x, z, true);
            mayCollide |= possible.collides(box, x, z, false);
        }
        if (certainlyCollides) {
            return TriState.TRUE;
        }
        return mayCollide ? TriState.UNKNOWN : TriState.FALSE;
    }

    // CollisionGetter.clipIncludingBorder
    public boolean mayCutOffAt(PossiblePosition point, PossiblePosition behind) {
        behind.set(point);
        boolean atSide = false;
        for (int index = 0; index < SIDES.size(); index++) {
            Direction side = SIDES.get(index);
            boolean alongX = side == Direction.WEST || side == Direction.EAST;
            if (mayHaveEdgeAt(side, alongX ? point.minX() : point.minZ(), CLAMP_ROOM)) {
                atSide = true;
                behind.include(
                        point.minX() + MAX_LOOK * side.stepX(), point.minY(), point.minZ() + MAX_LOOK * side.stepZ());
            }
        }
        return atSide;
    }

    public TriState isWithinBounds(double x, double z) {
        if (wellWithin(x, z, x, z, 0.0)) {
            return TriState.TRUE;
        }
        boolean certainlyWithin = true;
        boolean mayBeWithin = false;
        for (int index = 0; index < extent.possibleCount(); index++) {
            BorderExtent possible = extent.possible(index);
            certainlyWithin &= possible.isWithinBounds(x, z, false);
            mayBeWithin |= possible.isWithinBounds(x, z, true);
        }
        if (certainlyWithin) {
            return TriState.TRUE;
        }
        return mayBeWithin ? TriState.UNKNOWN : TriState.FALSE;
    }

    public boolean certainlyOutside(double minX, double minZ, double maxX, double maxZ) {
        for (int index = 0; index < extent.possibleCount(); index++) {
            BorderExtent possible = extent.possible(index);
            boolean beyond = maxX < possible.line(Direction.WEST, true)
                    || minX >= possible.line(Direction.EAST, true)
                    || maxZ < possible.line(Direction.NORTH, true)
                    || minZ >= possible.line(Direction.SOUTH, true);
            if (!beyond) {
                return false;
            }
        }
        return true;
    }

    public boolean certainlyOutside(int blockX, int blockZ) {
        return certainlyOutside(blockX, blockZ, blockX, blockZ);
    }

    private boolean mayHaveEdgeAt(Direction side, double coordinate, double reach) {
        for (int index = 0; index < extent.possibleCount(); index++) {
            BorderExtent possible = extent.possible(index);
            double small = possible.edge(side, false);
            double large = possible.edge(side, true);
            boolean atEdge =
                    Math.min(small, large) - reach <= coordinate && coordinate <= Math.max(small, large) + reach;
            if (atEdge) {
                return true;
            }
        }
        return false;
    }
}
