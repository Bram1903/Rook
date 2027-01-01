/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.dimensions.attachment.PooledAttachments;
import org.jspecify.annotations.Nullable;

public record EntityDimensions(
        float width,
        float height,
        float eyeHeight,
        boolean fixed,
        @Nullable PooledAttachments attachments) {
    public static EntityDimensions scalable(float width, float height, float eyeHeight) {
        return new EntityDimensions(width, height, eyeHeight, false, PooledAttachments.fallback(height));
    }

    public static EntityDimensions fixed(float width, float height, float eyeHeight) {
        return new EntityDimensions(width, height, eyeHeight, true, PooledAttachments.fallback(height));
    }

    public EntityDimensions scaled(float factor) {
        return scaled(factor, factor);
    }

    public EntityDimensions scaled(float horizontal, float vertical) {
        if (fixed || (horizontal == 1.0F && vertical == 1.0F)) {
            return this;
        }
        return new EntityDimensions(
                width * horizontal,
                height * vertical,
                eyeHeight * vertical,
                false,
                attachments == null ? null : attachments.scaled(horizontal, vertical, horizontal));
    }

    public EntityDimensions resized(float width, float height, float eyeHeight) {
        return new EntityDimensions(
                width, height, eyeHeight, fixed, attachments == null ? null : PooledAttachments.fallback(height));
    }

    public Box boundingBox(double x, double y, double z) {
        float halfWidth = width / 2.0F;
        return Box.of(x - halfWidth, y, z - halfWidth, x + halfWidth, y + height, z + halfWidth);
    }
}
