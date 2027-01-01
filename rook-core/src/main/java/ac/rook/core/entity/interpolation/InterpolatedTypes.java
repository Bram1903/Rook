/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.state.TriState;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityKind;
import ac.rook.protocol.world.entity.EntityType;

import java.util.Set;
import java.util.function.Function;

// which entities the client interpolates, and over how many ticks
public final class InterpolatedTypes {

    private static final int LINEAR_STEPS = 3; // InterpolationHandler.DEFAULT_INTERPOLATION_STEPS
    private static final int PLAYER_STEPS = 3; // Player.createInterpolationHandler of 26.4
    private static final int OLD_MINECART_STEPS = 5; // OldMinecartBehavior.lerpTo of 1.21.4, 3 + 2
    private static final Identifier MINECART_IMPROVEMENTS = Identifier.withDefaultNamespace("minecart_improvements");

    private static final Set<EntityType> ATTACHED_TO_BLOCK =
            Set.of(EntityType.ITEM_FRAME, EntityType.GLOW_ITEM_FRAME, EntityType.PAINTING, EntityType.LEASH_KNOT);
    private static final Set<EntityType> STANDING_STILL = Set.of(
            EntityType.END_CRYSTAL,
            EntityType.INTERACTION,
            EntityType.ITEM_FRAME,
            EntityType.GLOW_ITEM_FRAME,
            EntityType.PAINTING,
            EntityType.LEASH_KNOT);

    private static final Set<EntityType> WITHOUT_PHYSICS = Set.of(EntityType.ENDER_DRAGON, EntityType.VEX);

    private final Protocol protocol;
    private final GameData data;
    private final Function<Identifier, TriState> enabledFeatures;

    public InterpolatedTypes(Protocol protocol, GameData data, Function<Identifier, TriState> enabledFeatures) {
        this.protocol = protocol;
        this.data = data;
        this.enabledFeatures = enabledFeatures;
    }

    // Entity.tick moves none of these on a client
    public static boolean standsStill(EntityType type) {
        return STANDING_STILL.contains(type);
    }

    // BlockAttachedEntity
    public static boolean attachedToBlock(EntityType type) {
        return ATTACHED_TO_BLOCK.contains(type);
    }

    public boolean interpolates(EntityType type) {
        return living(type) || boatOrMinecart(type);
    }

    public boolean lidMayPush(EntityType type) {
        return (interpolates(type) || type.equals(EntityType.END_CRYSTAL)) && !WITHOUT_PHYSICS.contains(type);
    }

    public boolean modelled(EntityType type) {
        boolean featuresUnknown = minecart(type) && useExperimentalMovement().isUnknown();
        return interpolates(type) && !featuresUnknown;
    }

    private TriState useExperimentalMovement() {
        return enabledFeatures.apply(MINECART_IMPROVEMENTS);
    }

    public boolean followsTrack(EntityType type) {
        return minecart(type) && useExperimentalMovement().isTrue();
    }

    public boolean mayFollowTrack(EntityType type) {
        return minecart(type) && useExperimentalMovement().canBeTrue();
    }

    public boolean slowedInLastTick() {
        return protocol.isAtLeast(Release.V26_3);
    }

    public int interpolationTicks(EntityType type) {
        if (!living(type)) {
            return vehicleSteps(type);
        }
        if (protocol.isAtLeast(Release.V26_4) && type.equals(EntityType.PLAYER)) {
            return PLAYER_STEPS;
        }
        return protocol.isAtLeast(Release.V26_3) ? data.updateInterval(type) : LINEAR_STEPS;
    }

    public boolean stopsWithoutAi(EntityType type) {
        return type.equals(EntityType.ENDER_DRAGON) && protocol.isBefore(Release.V26_3);
    }

    public boolean minecart(EntityType type) {
        return data.isOfKind(type, EntityKind.MINECART);
    }

    public boolean living(EntityType type) {
        return data.isOfKind(type, EntityKind.LIVING) && !type.equals(EntityType.SHULKER);
    }

    public boolean boatOrMinecart(EntityType type) {
        return boat(type) || minecart(type);
    }

    public boolean boat(EntityType type) {
        return data.isOfKind(type, EntityKind.BOAT);
    }

    private int vehicleSteps(EntityType type) {
        return protocol.isBefore(Release.V1_21_5) && minecart(type) ? OLD_MINECART_STEPS : LINEAR_STEPS;
    }
}
