/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.movement.codec;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantSetCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.world.entity.movement.Relative;

import java.util.List;
import java.util.Set;

public final class RelativeCodecs {
    private static final List<Relative> WITH_MOTION = List.of(
            Relative.X,
            Relative.Y,
            Relative.Z,
            Relative.YAW,
            Relative.PITCH,
            Relative.DELTA_X,
            Relative.DELTA_Y,
            Relative.DELTA_Z,
            Relative.ROTATE_DELTA);

    public Codec<Set<Relative>> integer() {
        return new ConstantSetCodec<>(new IntCodec(), WITH_MOTION);
    }
}
