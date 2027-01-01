/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.update;

import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class EntityUpdates {

    public static final int MAX_STORED = 16;

    private final List<EntityUpdate> updates = new ArrayList<>(MAX_STORED + 1);
    private final List<EntityUpdate> view = Collections.unmodifiableList(updates);
    private final PossiblePosition positions;
    private final PossiblePosition bounds = new PossiblePosition();
    private final PossiblePosition last;

    @Getter
    private int lastTick;

    private double moved;
    private boolean rounded;
    private @Nullable SeparatingSide clear;

    public EntityUpdates(double x, double y, double z) {
        this.positions = new PossiblePosition(x, y, z);
        this.last = new PossiblePosition(x, y, z);
    }

    public void add(EntityUpdate update) {
        updates.add(update);
        lastTick = update.tick();
        include(update);
        boundsChanged();
    }

    private void include(EntityUpdate update) {
        switch (update) {
            case EntityUpdate.Move move -> positions.include(move.x(), move.y(), move.z());
            case EntityUpdate.SteppedMove move -> move.path().includeInto(positions);
            case EntityUpdate.Rotate _, EntityUpdate.OfFlight _ -> {}
            case EntityUpdate.Sync sync -> {
                positions.include(sync.x(), sync.y(), sync.z());
                if (sync.path() != null) {
                    sync.path().includeInto(positions);
                }
            }
            case EntityUpdate.Teleport teleport -> include(teleport);
            case EntityUpdate.SetPos setPos -> include(setPos.destination());
            case EntityUpdate.MinecartSteps steps -> {
                PossiblePosition stepsEnd = new PossiblePosition();
                for (int step = 0; step < steps.size(); step++) {
                    positions.include(stepsEnd.set(steps.x(step), steps.y(step), steps.z(step))
                            .inflate(EntityUpdate.MinecartSteps.PARTIAL_TICK_ROUNDING));
                }
            }
        }
    }

    private void include(Box box) {
        positions.include(box.minX(), box.minY(), box.minZ()).include(box.maxX(), box.maxY(), box.maxZ());
    }

    private void include(EntityUpdate.Teleport teleport) {
        double minX = (teleport.relativeX() ? positions.minX() : 0.0) + teleport.x();
        double minY = (teleport.relativeY() ? positions.minY() : 0.0) + teleport.y();
        double minZ = (teleport.relativeZ() ? positions.minZ() : 0.0) + teleport.z();
        double maxX = (teleport.relativeX() ? positions.maxX() : 0.0) + teleport.x();
        double maxY = (teleport.relativeY() ? positions.maxY() : 0.0) + teleport.y();
        double maxZ = (teleport.relativeZ() ? positions.maxZ() : 0.0) + teleport.z();
        positions.include(minX, minY, minZ).include(maxX, maxY, maxZ);
    }

    private void boundsChanged() {
        rounded = false;
        if (clear != null) {
            clear.boundsChanged();
        }
    }

    public int size() {
        return updates.size();
    }

    public EntityUpdate get(int index) {
        return updates.get(index);
    }

    public List<EntityUpdate> list() {
        return view;
    }

    public EntityUpdate last() {
        return updates.getLast();
    }

    public void removeFirst(int count) {
        if (count == updates.size()) {
            updates.clear();
            return;
        }
        for (int removed = 0; removed < count; removed++) { // a sub list would allocate
            updates.removeFirst();
        }
    }

    public void replaceFirst(int count, PossiblePosition bounds) {
        int left = updates.size() - count;
        for (int index = 0; index < left; index++) {
            updates.set(index, updates.get(index + count));
        }
        while (updates.size() > left) {
            updates.removeLast();
        }
        positions.set(bounds);
        moved = 0.0;
        boundsChanged();
    }

    public void resetBounds(PossiblePosition position) {
        positions.set(position);
        moved = 0.0;
        for (int index = 0; index < updates.size(); index++) {
            include(updates.get(index));
        }
        boundsChanged();
    }

    public void storeLast(PossiblePosition position) {
        last.roundedFrom(position);
    }

    public PossiblePosition includeLast(PossiblePosition into) {
        return into.include(last);
    }

    public void include(PossiblePosition box) {
        positions.include(box);
        boundsChanged();
    }

    public void movedUpTo(double distance) {
        moved = Math.max(moved, distance);
        boundsChanged();
    }

    public PossiblePosition boundsBeforeMove(PossiblePosition into) {
        return into.roundedFrom(positions);
    }

    public void onApproach(@Nullable Runnable listener) {
        clear = listener != null ? new SeparatingSide(this, listener) : null;
    }

    public boolean isClearOf(AxisAlignedBox box, double sideways, double below, double above) {
        return clear != null && clear.find(box, sideways, below, above);
    }

    public PossiblePosition bounds() {
        if (!rounded) {
            bounds.roundedFrom(positions).inflate(moved);
            rounded = true;
        }
        return bounds;
    }

    public PossiblePosition boundsBeyond(double distance, PossiblePosition into) {
        double beyondMoved = Math.max(0.0, distance - moved);
        return into.set(bounds()).inflate(beyondMoved);
    }

    public boolean boundsIntersect(AxisAlignedBox box, double sideways, double below, double above) {
        return bounds().intersects(box, sideways, below, above);
    }

    public boolean lastIntersects(AxisAlignedBox box, double sideways, double below, double above) {
        return last.intersects(box, sideways, below, above);
    }
}
