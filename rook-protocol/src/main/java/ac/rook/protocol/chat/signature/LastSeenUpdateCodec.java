/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.signature;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.BitSet;

public final class LastSeenUpdateCodec implements Codec<LastSeenMessages> {
    private static final NumberCodec OFFSET = new VarIntCodec();
    private static final NumberCodec CHECKSUM = new ByteCodec();
    private static final int ACKNOWLEDGED_BITS = 20;
    private static final int ACKNOWLEDGED_BYTES = 3;

    private final boolean checksum;

    public LastSeenUpdateCodec(boolean checksum) {
        this.checksum = checksum;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = OFFSET.skip(buffer, index, end);
        if (at < 0 || end - at < ACKNOWLEDGED_BYTES) {
            return -1;
        }
        at += ACKNOWLEDGED_BYTES;
        return checksum ? CHECKSUM.skip(buffer, at, end) : at;
    }

    @Override
    public LastSeenMessages decode(Buffer buffer, int index) {
        int bits = OFFSET.skip(buffer, index, buffer.length());
        LastSeenMessages seen = LastSeenMessages.EMPTY
                .withOffset((int) OFFSET.decode(buffer, index))
                .withAcknowledged(BitSet.valueOf(new ByteSpan(buffer, bits, bits + ACKNOWLEDGED_BYTES).copy()));
        return checksum ? seen.withChecksum((byte) CHECKSUM.decode(buffer, bits + ACKNOWLEDGED_BYTES)) : seen;
    }

    @Override
    public int encode(Buffer buffer, int index, LastSeenMessages value) {
        BitSet acknowledged = value.acknowledged();
        if (acknowledged.length() > ACKNOWLEDGED_BITS) {
            throw new IllegalArgumentException("Cannot acknowledge a message before the last " + ACKNOWLEDGED_BITS);
        }
        int at = OFFSET.encode(buffer, index, value.offset());
        byte[] bytes = acknowledged.toByteArray();
        for (int sent = 0; sent < ACKNOWLEDGED_BYTES; sent++) {
            buffer.putByte(at++, sent < bytes.length ? bytes[sent] : 0);
        }
        return checksum ? CHECKSUM.encode(buffer, at, value.checksum()) : at;
    }
}
