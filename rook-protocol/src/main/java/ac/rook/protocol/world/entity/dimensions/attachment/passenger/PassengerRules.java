/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment.passenger;

import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;

import java.util.Set;

public final class PassengerRules {
    private static final Set<EntityType> REARING = Set.of(
            EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE);
    private static final Set<EntityType> CUBES =
            Set.of(EntityType.SLIME, EntityType.MAGMA_CUBE, EntityType.SULFUR_CUBE);
    private static final Set<EntityType> CAMELS = Set.of(EntityType.CAMEL, EntityType.CAMEL_HUSK);
    private static final float CHEST_BOAT_ALONE = 0.15F;

    private final Protocol protocol;
    private final DefaultPassenger seat;
    private final RearingPassenger rearing;
    private final CubePassenger cube = new CubePassenger();
    private final CamelPassenger camel;
    private final MinecartPassenger minecart;

    public PassengerRules(Protocol protocol) {
        this.protocol = protocol;
        this.seat = new DefaultPassenger();
        this.rearing = new RearingPassenger(seat);
        this.camel = new CamelPassenger(protocol.isAtLeast(Release.V26_2));
        this.minecart = new MinecartPassenger(seat);
    }

    public PassengerRule ruleOf(EntityType vehicle) {
        String name = vehicle.identifier().path();
        if (name.endsWith("boat") || name.endsWith("raft")) {
            boolean chest = name.endsWith("chest_boat") || name.endsWith("chest_raft");
            boolean raft = name.endsWith("raft");
            return new BoatPassenger(chest ? CHEST_BOAT_ALONE : 0.0F, raft);
        }
        if (name.endsWith("minecart")) {
            return minecart;
        }
        if (CAMELS.contains(vehicle)) {
            return camel;
        }
        if (REARING.contains(vehicle)) {
            return rearing;
        }
        return CUBES.contains(vehicle) ? cube : seat;
    }

    public float ageScale(EntityType vehicle, boolean baby) {
        if (!baby) {
            return 1.0F;
        }
        if (CAMELS.contains(vehicle)) {
            return protocol.isAtLeast(Release.V26_1) ? 0.6F : 0.45F;
        }
        return 0.5F;
    }
}
