/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.world.entity.data.field.animal.SnifferState;
import ac.rook.protocol.world.entity.data.field.animal.fish.PuffState;
import ac.rook.protocol.world.entity.variant.SalmonVariant;
import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public interface EntityDimensionsContext {

    EntityDimensionsContext EMPTY = new EntityDimensionsContext() {};

    default boolean baby() {
        return false;
    }

    default double scale() {
        return 1.0;
    }

    default int size() {
        return 1;
    }

    default int phantomSize() {
        return 0;
    }

    default boolean marker() {
        return false;
    }

    default float radius() {
        return 3.0F;
    }

    default float interactionWidth() {
        return 1.0F;
    }

    default float interactionHeight() {
        return 1.0F;
    }

    default PuffState puffState() {
        return PuffState.SMALL;
    }

    default SalmonVariant salmonVariant() {
        return SalmonVariant.MEDIUM;
    }

    default SnifferState snifferState() {
        return SnifferState.IDLING;
    }

    default Direction direction() {
        return Direction.SOUTH;
    }

    default int paintingWidth() {
        return 1;
    }

    default int paintingHeight() {
        return 1;
    }

    default @Nullable ItemStack framedItem() {
        return null;
    }

    default Direction attachFace() {
        return Direction.DOWN;
    }

    default float peekAmount() {
        return 0.0F;
    }

    default boolean passenger() {
        return false;
    }

    default float standingAnimationScale() {
        return 0.0F;
    }

    default long poseTime() {
        return Long.MAX_VALUE;
    }
}
