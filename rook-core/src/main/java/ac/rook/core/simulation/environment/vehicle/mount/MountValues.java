/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle.mount;

import ac.rook.core.math.Span;
import ac.rook.core.player.replica.vehicle.mount.Mount;
import ac.rook.core.simulation.environment.modifier.ActiveEffects;
import ac.rook.core.simulation.environment.modifier.AttributeValues;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.EntityTypeTags;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.Set;

final class MountValues {

    private static final double FLUID_JUMP_THRESHOLD = 0.4; // LivingEntity.getFluidJumpThreshold, an eye above 0.4

    private final ActiveEffects activeEffects = new ActiveEffects();
    private final ProtocolUser user;
    private final boolean mountsFloat;
    private final boolean staysWithoutAi;
    private final AttributeValues attributes;

    private @Nullable Mount mount;

    MountValues(ProtocolUser user) {
        this.user = user;
        this.mountsFloat = user.protocol().isAtLeast(Release.V1_21_11);
        this.staysWithoutAi = user.protocol().isAtLeast(Release.V1_21_5)
                && user.protocol().isBefore(Release.V1_21_6); // Mob.canSimulateMovement
        this.attributes = new AttributeValues(
                attribute -> Objects.requireNonNull(mount).attributes().value(attribute));
    }

    void applyTo(Tick tick, Mount mount) {
        this.mount = mount;
        applyAttributes(tick, mount);
        activeEffects.applyTo(tick, mount.effects());
        tick.fluid().jumpThreshold().set(FLUID_JUMP_THRESHOLD);
        tick.vehicle().ridden().floats(mountsFloat ? floats(mount.type()) : TriState.FALSE);
        tick.vehicle().ridden().staysInPlace(staysWithoutAi ? mount.noAi().is(true) : TriState.FALSE);
    }

    private void applyAttributes(Tick tick, Mount mount) {
        Span stepHeight = tick.attributes().stepHeight();
        attributes.applyTo(tick.attributes());
        mount.attributes().frost().applyTo(tick.attributes().movementSpeed());
        // LivingEntity.maxUpStep, a player in control
        stepHeight.set(Math.max(stepHeight.min(), 1.0), Math.max(stepHeight.max(), 1.0));
        tick.vehicle().ridden().speedAttribute().set(tick.attributes().movementSpeed());
    }

    // a server before 1.21.11 has no such tag, where a newer client may
    private TriState floats(EntityType type) {
        Set<EntityType> floating =
                user.data().registry(Registries.ENTITY_TYPE).tag(EntityTypeTags.CAN_FLOAT_WHILE_RIDDEN);
        return floating.isEmpty() ? TriState.UNKNOWN : TriState.of(floating.contains(type));
    }
}
