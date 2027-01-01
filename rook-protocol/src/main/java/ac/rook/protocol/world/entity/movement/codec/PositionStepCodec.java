/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.movement.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.PositionStep;

public final class PositionStepCodec implements Codec<PositionStep> {
    private static final Codec<Vector3d> POSITION = new Vector3dCodec();
    private static final NumberCodec TICK_OFFSET = new VarIntCodec();

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = POSITION.skip(buffer, index, end);
        return at < 0 ? -1 : TICK_OFFSET.skip(buffer, at, end);
    }

    @Override
    public PositionStep decode(Buffer buffer, int index) {
        return new PositionStep(POSITION.decode(buffer, index), (int)
                TICK_OFFSET.decode(buffer, POSITION.skip(buffer, index, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, PositionStep value) {
        return TICK_OFFSET.encode(buffer, POSITION.encode(buffer, index, value.position()), value.tickOffset());
    }
}
