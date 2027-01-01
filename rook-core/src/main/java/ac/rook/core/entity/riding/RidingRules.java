/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding;

import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityKind;
import ac.rook.protocol.world.entity.EntityType;

import java.util.Set;

public final class RidingRules {

    private static final Set<EntityType> HORSES = Set.of( // AbstractHorse
            EntityType.HORSE,
            EntityType.DONKEY,
            EntityType.MULE,
            EntityType.SKELETON_HORSE,
            EntityType.ZOMBIE_HORSE,
            EntityType.CAMEL,
            EntityType.CAMEL_HUSK,
            EntityType.LLAMA,
            EntityType.TRADER_LLAMA);

    private static final Set<EntityType> NAUTILUSES = Set.of(EntityType.NAUTILUS, EntityType.ZOMBIE_NAUTILUS);

    // each type whose getControllingPassenger names a player, beside AbstractBoat
    private static final Set<EntityType> STEERED = Set.of(
            EntityType.PIG,
            EntityType.STRIDER,
            EntityType.HAPPY_GHAST,
            EntityType.NAUTILUS,
            EntityType.ZOMBIE_NAUTILUS);

    private final Protocol protocol;
    private final GameData data;

    public RidingRules(Protocol protocol, GameData data) {
        this.protocol = protocol;
        this.data = data;
    }

    public boolean mayHaveControllingPassenger(EntityType type) {
        return HORSES.contains(type) || STEERED.contains(type) || data.isOfKind(type, EntityKind.BOAT);
    }

    // HasCustomInventoryScreen, whose inventory the client requests in place of its own
    public boolean opensInventory(EntityType type) {
        return HORSES.contains(type) || NAUTILUSES.contains(type) || isChestBoat(type);
    }

    private boolean isChestBoat(EntityType type) {
        String name = type.identifier().path();
        return data.isOfKind(type, EntityKind.BOAT) && (name.endsWith("chest_boat") || name.endsWith("chest_raft"));
    }

    public boolean mountRotatesRider(EntityType vehicle) {
        return protocol.isAtLeast(Release.V1_21_9) && HORSES.contains(vehicle); // AbstractHorse.addPassenger
    }

    // LivingEntity.lerpTo, which InterpolationHandler replaced
    public boolean interpolatesToFixedTarget() {
        return protocol.isBefore(Release.V1_21_5);
    }

    public boolean vehicleBeforeBlockEntities() {
        return protocol.isBefore(Release.V26_3);
    }
}
