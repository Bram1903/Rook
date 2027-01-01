/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.movement.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.geometry.rotation.ByteRotationCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.MinecartStep;

public final class MinecartStepCodec implements Codec<MinecartStep> {
    private static final Codec<Vector3d> VECTOR = new Vector3dCodec();
    private static final Codec<Rotation> ROTATION = new ByteRotationCodec();
    private static final int SIZE = 6 * Double.BYTES + 2 + Float.BYTES;
    private static final int ROTATION_AT = 6 * Double.BYTES;
    private static final int WEIGHT_AT = ROTATION_AT + 2;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public MinecartStep decode(Buffer buffer, int index) {
        return MinecartStep.of(
                VECTOR.decode(buffer, index),
                VECTOR.decode(buffer, index + 3 * Double.BYTES),
                ROTATION.decode(buffer, index + ROTATION_AT),
                Float.intBitsToFloat(buffer.intAt(index + WEIGHT_AT)));
    }

    @Override
    public int encode(Buffer buffer, int index, MinecartStep value) {
        int at = VECTOR.encode(buffer, index, value.position());
        at = VECTOR.encode(buffer, at, value.motion());
        at = ROTATION.encode(buffer, at, value.rotation());
        buffer.putInt(at, Float.floatToRawIntBits(value.weight()));
        return at + Float.BYTES;
    }
}
