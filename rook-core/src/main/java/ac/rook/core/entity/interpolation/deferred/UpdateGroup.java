/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.deferred;

import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

final class UpdateGroup {

    @Getter(AccessLevel.PACKAGE)
    private final PossiblePosition ends = new PossiblePosition();

    @Getter(AccessLevel.PACKAGE)
    private int size;

    @Getter(AccessLevel.PACKAGE)
    private long handledAt;

    @Getter(AccessLevel.PACKAGE)
    private int pathTicks;

    @Getter(AccessLevel.PACKAGE)
    private boolean rotates;

    @Getter(AccessLevel.PACKAGE)
    private boolean rotatesFirst;

    @Getter(AccessLevel.PACKAGE)
    private boolean hasRotation;

    @Getter(AccessLevel.PACKAGE)
    private boolean onlyMoves;

    UpdateGroup() {
        clear();
    }

    void clear() {
        ends.clear();
        size = 0;
        pathTicks = 0;
        rotates = false;
        rotatesFirst = false;
        hasRotation = false;
        onlyMoves = true;
    }

    void add(EntityUpdate update) {
        size++;
        switch (update) {
            case EntityUpdate.Move move -> {
                hasRotation |= move.rotation() != null;
                ends.include(move.x(), move.y(), move.z());
            }
            case EntityUpdate.SteppedMove move -> {
                hasRotation |= move.rotation() != null;
                addPath(move.path());
            }
            case EntityUpdate.Sync sync -> {
                hasRotation = true;
                ends.include(sync.x(), sync.y(), sync.z());
                addPath(sync.path());
            }
            case EntityUpdate.Rotate _ -> {
                hasRotation = true;
                rotates = true;
                rotatesFirst |= size == 1;
            }
            case EntityUpdate.Teleport _,
                    EntityUpdate.SetPos _,
                    EntityUpdate.MinecartSteps _,
                    EntityUpdate.OfFlight _ -> onlyMoves = false;
        }
    }

    private void addPath(@Nullable SteppedPath path) {
        if (path != null) {
            path.includeInto(ends);
            pathTicks += path.totalTicks();
        }
    }

    void close(int size, long handledAt) {
        this.size = size;
        this.handledAt = handledAt;
    }
}
