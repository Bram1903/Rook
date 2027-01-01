/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.row;

import ac.rook.core.recording.bytes.ByteReader;
import ac.rook.core.recording.file.schema.Schema;
import lombok.Getter;

@Getter
public final class Rows {

    private final byte[] bytes;
    private final Descriptions descriptions;
    private final ByteReader in;
    private int number;
    private byte[] description = new byte[1];
    private long nanos;
    private long serial;
    private int valuesStart;
    private int valuesLength;

    Rows(byte[] bytes, int length, Descriptions descriptions) {
        this.bytes = bytes;
        this.descriptions = descriptions;
        this.in = new ByteReader(bytes, 0, length);
    }

    public boolean next() {
        if (in.left() == 0) {
            return false;
        }
        number = (int) in.varLong();
        description = descriptions.bytes(number);
        nanos += in.signed();
        serial = packet() ? in.varLong() : 0;
        valuesLength = (int) in.varLong();
        valuesStart = in.skip(valuesLength);
        return true;
    }

    public boolean packet() {
        return description[0] == Schema.PACKET;
    }
}
