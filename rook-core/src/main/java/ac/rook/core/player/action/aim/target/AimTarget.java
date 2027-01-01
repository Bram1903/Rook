/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.target;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.action.aim.AimHistory;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class AimTarget {

    private static final int MAX_TICKS = 40;

    @Getter
    private final AimHistory<TargetPosition> positions = new AimHistory<>(MAX_TICKS, TargetPosition::new);

    @Getter
    private int entityId;

    private int ticksAway;

    void start(int entityId) {
        this.entityId = entityId;
        positions.clear();
        ticksAway = 0;
    }

    void update(@Nullable TrackedEntity entity, PossiblePosition eyes, long tick, double range) {
        TargetPosition position = positions.next();
        position.set(entity, eyes, tick);
        ticksAway = position.distance() <= range ? 0 : ticksAway + 1;
    }

    int ticksAway() {
        return ticksAway;
    }

    double distance() {
        return positions.get(0).distance();
    }
}
