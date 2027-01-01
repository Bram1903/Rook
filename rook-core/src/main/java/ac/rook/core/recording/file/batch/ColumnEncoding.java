/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.batch;

import ac.rook.core.recording.bytes.ByteWriter;

public final class ColumnEncoding {

    public static final int PLAIN = 0;
    public static final int SPLIT = 1;
    public static final int DELTA = 2; // split, each byte as its difference from the row before

    private ColumnEncoding() {}

    public static void write(int encoding, byte[] rows, int width, int count, ByteWriter out) {
        int at = out.skip(width * count);
        byte[] into = out.array();
        for (int column = 0; column < width; column++) {
            int previous = 0;
            for (int index = column; index < width * count; index += width) {
                byte value = rows[index];
                into[at++] = (byte) (value - previous);
                previous = encoding == DELTA ? value : 0;
            }
        }
    }

    public static byte[] read(int encoding, byte[] from, int start, int width, int count) {
        byte[] rows = new byte[width * count];
        int at = start;
        for (int column = 0; column < width; column++) {
            int previous = 0;
            for (int index = column; index < rows.length; index += width) {
                rows[index] = (byte) (from[at++] + previous);
                previous = encoding == DELTA ? rows[index] : 0;
            }
        }
        return rows;
    }
}
