/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.dimensions;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.world.entity.data.field.animal.SnifferState;
import ac.rook.protocol.world.entity.data.field.animal.fish.PuffState;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;
import ac.rook.protocol.world.entity.variant.SalmonVariant;
import ac.rook.protocol.world.item.ItemStack;
import lombok.AccessLevel;
import lombok.With;
import org.jspecify.annotations.Nullable;

record DimensionsContext(
        @With(AccessLevel.PACKAGE) Pose pose,
        boolean baby,
        @With(AccessLevel.PACKAGE) double scale,
        int size,
        int phantomSize,
        boolean marker,
        float radius,
        float interactionWidth,
        float interactionHeight,
        boolean interactionSized,
        PuffState puffState,
        SalmonVariant salmonVariant,
        SnifferState snifferState,
        Direction direction,
        int paintingWidth,
        int paintingHeight,
        @Nullable ItemStack framedItem,
        Direction attachFace,
        @With(AccessLevel.PACKAGE) float peekAmount,
        boolean passenger,
        float standingAnimationScale,
        long poseTime)
        implements EntityDimensionsContext {

    static DimensionsContext defaults(@Nullable Direction direction) {
        EntityDimensionsContext defaults = EntityDimensionsContext.EMPTY;
        return new DimensionsContext(
                Pose.STANDING,
                defaults.baby(),
                defaults.scale(),
                defaults.size(),
                defaults.phantomSize(),
                defaults.marker(),
                defaults.radius(),
                defaults.interactionWidth(),
                defaults.interactionHeight(),
                false,
                defaults.puffState(),
                defaults.salmonVariant(),
                defaults.snifferState(),
                direction != null ? direction : defaults.direction(),
                defaults.paintingWidth(),
                defaults.paintingHeight(),
                defaults.framedItem(),
                defaults.attachFace(),
                defaults.peekAmount(),
                defaults.passenger(),
                defaults.standingAnimationScale(),
                defaults.poseTime());
    }

    DimensionsContext withPassenger(boolean passenger) {
        return new DimensionsContext(
                passenger ? Pose.STANDING : pose,
                baby,
                scale,
                size,
                phantomSize,
                marker,
                radius,
                interactionWidth,
                interactionHeight,
                interactionSized,
                puffState,
                salmonVariant,
                snifferState,
                direction,
                paintingWidth,
                paintingHeight,
                framedItem,
                attachFace,
                peekAmount,
                passenger,
                standingAnimationScale,
                poseTime);
    }

    DimensionsContext withAnimation(float standingAnimationScale, long poseTime) {
        return new DimensionsContext(
                pose,
                baby,
                scale,
                size,
                phantomSize,
                marker,
                radius,
                interactionWidth,
                interactionHeight,
                interactionSized,
                puffState,
                salmonVariant,
                snifferState,
                direction,
                paintingWidth,
                paintingHeight,
                framedItem,
                attachFace,
                peekAmount,
                passenger,
                standingAnimationScale,
                poseTime);
    }
}
