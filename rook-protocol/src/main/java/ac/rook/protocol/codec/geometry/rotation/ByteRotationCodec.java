/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.rotation;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.geometry.direction.Rotation;

public final class ByteRotationCodec implements Codec<Rotation> {
    private static final int SIZE = 2 * Byte.BYTES;

    private final int yawAt;
    private final int pitchAt;

    public ByteRotationCodec() {
        this(0, 1);
    }

    private ByteRotationCodec(int yawAt, int pitchAt) {
        this.yawAt = yawAt;
        this.pitchAt = pitchAt;
    }

    // an added entity that is no mob sends its pitch before its yaw
    public static ByteRotationCodec pitchFirst() {
        return new ByteRotationCodec(1, 0);
    }

    @Override
    public int fixedSize() {
        return SIZE;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public Rotation decode(Buffer buffer, int index) {
        return new Rotation(
                ByteAngleCodec.degrees(buffer.byteAt(index + yawAt)),
                ByteAngleCodec.degrees(buffer.byteAt(index + pitchAt)));
    }

    @Override
    public int encode(Buffer buffer, int index, Rotation value) {
        buffer.putByte(index + yawAt, ByteAngleCodec.steps(value.yaw()));
        buffer.putByte(index + pitchAt, ByteAngleCodec.steps(value.pitch()));
        return index + SIZE;
    }
}
