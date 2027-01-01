/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.movement.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.DeltaStep;

public final class DeltaStepCodec implements Codec<DeltaStep> {
    private static final NumberCodec TICKS = new VarIntCodec();

    private final Codec<Vector3d> delta;

    public DeltaStepCodec(Codec<Vector3d> delta) {
        this.delta = delta;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TICKS.skip(buffer, index, end);
        return at < 0 ? -1 : delta.skip(buffer, at, end);
    }

    @Override
    public DeltaStep decode(Buffer buffer, int index) {
        return DeltaStep.of(delta.decode(buffer, deltaStart(buffer, index)), (int) TICKS.decode(buffer, index));
    }

    public int deltaStart(Buffer buffer, int index) {
        return TICKS.skip(buffer, index, buffer.length());
    }

    @Override
    public int encode(Buffer buffer, int index, DeltaStep value) {
        return delta.encode(buffer, TICKS.encode(buffer, index, value.ticks()), value.delta());
    }
}
