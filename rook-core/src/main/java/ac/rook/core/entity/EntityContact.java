/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.protocol.world.entity.EntityType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

@Getter
@RequiredArgsConstructor
public enum EntityContact {
    NONE(0.0, false, false),
    STOPS_BOATS(0.0, false, false), // AbstractMinecart.isPushable, Parrot.isPushable, but neither pushes a player
    PUSHES(0.0, false, false),
    CROWDS(0.0, false, false), // LivingEntity.pushEntities, which leaves out no player it touches
    COLLIDES(0.0, true, false),
    BOAT(0.2F, true, false), // AbstractBoat.tick, getBoundingBox().inflate(0.2F, -0.01F, 0.2F)
    SHULKER(0.0, true, true);

    public static final double BOAT_PUSH_HEIGHT = -0.01F;
    public static final double SHELL_PEEK = 1.0; // Shulker.getProgressDeltaAabb, a shell open all the way
    public static final double SHELL_PUSH_PER_TICK = 0.0785; // Shulker.onPeekAmountChange, at its steepest

    private static final Set<EntityType> PUSH_NO_PLAYER = Set.of( // Bat.pushEntities, ArmorStand
            EntityType.BAT, EntityType.ARMOR_STAND);

    private static final Set<EntityType> PUSHES_OTHERWISE = Set.of( // EnderDragon.aiStep, Vex.tick, SulfurCube.doPush
            EntityType.ENDER_DRAGON, EntityType.VEX, EntityType.SULFUR_CUBE);

    private final double pushReach;
    private final boolean collides;
    private final boolean movesWithShell;

    // canBeCollidedWith: Shulker, HappyGhast, AbstractBoat
    static EntityContact of(EntityType type, InterpolatedTypes types) {
        if (EntityType.SHULKER.equals(type)) {
            return SHULKER;
        }
        if (EntityType.HAPPY_GHAST.equals(type)) {
            return COLLIDES;
        }
        if (types.boat(type)) {
            return BOAT;
        }
        if (types.minecart(type) || EntityType.PARROT.equals(type)) {
            return STOPS_BOATS; // AbstractMinecart.push, which the server alone runs, Parrot.doPush
        }
        if (!types.living(type) || PUSH_NO_PLAYER.contains(type)) {
            return NONE;
        }
        return PUSHES_OTHERWISE.contains(type) ? PUSHES : CROWDS;
    }
}
