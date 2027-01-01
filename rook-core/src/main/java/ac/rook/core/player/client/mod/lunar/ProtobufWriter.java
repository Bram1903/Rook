/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lunar;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

final class ProtobufWriter {
    private static final int VARINT = 0;
    private static final int DELIMITED = 2;

    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

    ProtobufWriter bool(int field, boolean value) {
        varint(field << 3 | VARINT);
        varint(value ? 1 : 0);
        return this;
    }

    ProtobufWriter text(int field, String value) {
        return delimited(field, value.getBytes(StandardCharsets.UTF_8));
    }

    ProtobufWriter message(int field, ProtobufWriter value) {
        return delimited(field, value.toArray());
    }

    byte[] toArray() {
        return bytes.toByteArray();
    }

    private ProtobufWriter delimited(int field, byte[] value) {
        varint(field << 3 | DELIMITED);
        varint(value.length);
        bytes.writeBytes(value);
        return this;
    }

    private void varint(int value) {
        int left = value;
        while ((left & ~0x7f) != 0) {
            bytes.write(left & 0x7f | 0x80);
            left >>>= Byte.SIZE - 1;
        }
        bytes.write(left);
    }
}
