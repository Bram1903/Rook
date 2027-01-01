/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.layout;

import ac.rook.protocol.geometry.shape.PooledShape;
import ac.rook.protocol.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

public record StateValues(
        StateLayout layout,
        int defaultPlace,
        float[] hardness,
        int[] flags,
        @Nullable PooledShape[] collision,
        @Nullable PooledShape[] outline,
        FluidState[] fluids) {}
