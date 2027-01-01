/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.Set;

final class RiderYaws {

    private static final Set<EntityType> FOLLOWS_RIDER_YAW = Set.of( // LivingEntity.travelRidden, getRiddenRotation
            EntityType.HORSE,
            EntityType.DONKEY,
            EntityType.MULE,
            EntityType.SKELETON_HORSE,
            EntityType.ZOMBIE_HORSE,
            EntityType.CAMEL,
            EntityType.CAMEL_HUSK,
            EntityType.PIG,
            EntityType.STRIDER,
            EntityType.HAPPY_GHAST,
            EntityType.NAUTILUS,
            EntityType.ZOMBIE_NAUTILUS);

    private final SplitState<@Nullable TrackedEntity> rider;
    private final YawRange yaws = new YawRange();
    private final YawRange eachRider = new YawRange();
    private @Nullable TrackedEntity newestRider;

    RiderYaws(Transactions transactions) {
        this.rider = transactions.splitState(null);
    }

    static boolean followsRiderYaw(EntityType type) {
        return FOLLOWS_RIDER_YAW.contains(type);
    }

    void rider(@Nullable TrackedEntity rider) {
        boolean rotatesThis = rider != null && rider.type().equals(EntityType.PLAYER);
        TrackedEntity rotating = rotatesThis ? rider : null;
        if (rotating != newestRider) {
            newestRider = rotating;
            this.rider.set(rotating);
        }
    }

    YawRange of(YawRange own, long tick) {
        if (rider.is(null).isTrue()) {
            return own;
        }
        yaws.set(own);
        for (int index = 0; index < rider.possibleCount() && !yaws.full(); index++) {
            TrackedEntity each = rider.possible(index);
            if (each != null) {
                each.position().previousRiderYaws(tick, eachRider);
                yaws.include(eachRider);
            }
        }
        return yaws;
    }
}
