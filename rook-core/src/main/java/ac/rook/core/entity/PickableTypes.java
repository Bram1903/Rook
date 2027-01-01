/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.EntityTypeTags;

import java.util.Set;

public final class PickableTypes {

    private static final Set<EntityType> NOT_EXACT = Set.of(
            EntityType.FALLING_BLOCK,
            EntityType.SHULKER_BULLET, // Projectile.getPickRadius
            EntityType.SMALL_FIREBALL,
            EntityType.TNT);

    private static final Set<EntityType> MOVES_BOUNDED =
            Set.of(EntityType.HAPPY_GHAST, EntityType.SHULKER, EntityType.STRIDER);

    private static final Set<EntityType> NOT_CERTAIN = Set.of(
            EntityType.CAMEL, // Camel.standUpInstantly
            EntityType.CAMEL_HUSK,
            EntityType.SULFUR_CUBE); // Entity.isPickable

    private static final Set<EntityType> NEVER = Set.of( // Entity.isPickable
            EntityType.AREA_EFFECT_CLOUD,
            EntityType.ARROW,
            EntityType.BLOCK_DISPLAY,
            EntityType.ENDER_DRAGON, // its parts are hit, which have ids of their own
            EntityType.EVOKER_FANGS,
            EntityType.EXPERIENCE_ORB,
            EntityType.EYE_OF_ENDER,
            EntityType.ITEM,
            EntityType.ITEM_DISPLAY,
            EntityType.LIGHTNING_BOLT,
            EntityType.MARKER,
            EntityType.SPECTRAL_ARROW,
            EntityType.TEXT_DISPLAY,
            EntityType.TRIDENT);

    private PickableTypes() {}

    // Entity.canBeHitByProjectile
    public static boolean maybe(EntityType type) {
        return !never(type) || type.equals(EntityType.ENDER_DRAGON);
    }

    // Projectile.getPickRadius
    public static double pickRadius(EntityType type, GameData data) {
        return redirectable(type, data) ? 1.0 : 0.0;
    }

    public static boolean redirectable(EntityType type, GameData data) {
        return data.registry(Registries.ENTITY_TYPE)
                .tag(EntityTypeTags.REDIRECTABLE_PROJECTILE)
                .contains(type);
    }

    public static boolean never(EntityType type) {
        return NEVER.contains(type);
    }

    public static boolean exact(EntityType type) {
        return !NOT_EXACT.contains(type);
    }

    static boolean movesBounded(EntityType type, InterpolatedTypes interpolatedTypes) {
        return MOVES_BOUNDED.contains(type) || interpolatedTypes.boatOrMinecart(type);
    }

    static boolean stopsPick(EntityType type, InterpolatedTypes interpolatedTypes) {
        boolean solid = InterpolatedTypes.standsStill(type)
                || interpolatedTypes.living(type)
                || movesBounded(type, interpolatedTypes);
        return solid && !never(type) && exact(type) && !NOT_CERTAIN.contains(type);
    }
}
