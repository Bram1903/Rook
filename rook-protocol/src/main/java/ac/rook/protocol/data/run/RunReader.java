/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.run;

import ac.rook.protocol.data.file.ByteReader;

public final class RunReader {
    private static final int KIND_BITS = 2;
    private static final int KIND_MASK = (1 << KIND_BITS) - 1;
    private static final int MAXIMUM_LENGTH = 1 << 24;

    private final ByteReader reader;

    public RunReader(ByteReader reader) {
        this.reader = reader;
    }

    public int[] read(int valueCount) {
        int runCount = reader.readCount();
        RunKind[] kinds = new RunKind[runCount];
        int[] lengths = new int[runCount];
        int[] firsts = new int[runCount];
        int total = 0;
        for (int run = 0; run < runCount; run++) {
            int header = reader.readVarInt();
            if (header < 0) {
                throw reader.malformed("has a run header of " + header);
            }
            kinds[run] = kindOf(header & KIND_MASK);
            lengths[run] = header >>> KIND_BITS;
            if (lengths[run] == 0) {
                throw reader.malformed("has an empty run");
            }
            if (lengths[run] > MAXIMUM_LENGTH - total) {
                throw reader.malformed("has runs longer than " + MAXIMUM_LENGTH + " values");
            }
            total += lengths[run];
            firsts[run] = kinds[run] == RunKind.NO_VALUE ? -1 : readFirst(kinds[run], lengths[run], valueCount);
        }
        int[] values = new int[total];
        int position = 0;
        for (int run = 0; run < runCount; run++) {
            for (int index = 0; index < lengths[run]; index++) {
                values[position++] = switch (kinds[run]) {
                    case NO_VALUE -> -1;
                    case RISING -> firsts[run] + index;
                    case SAME -> firsts[run];
                };
            }
        }
        return values;
    }

    private RunKind kindOf(int code) {
        try {
            return RunKind.of(code);
        } catch (IllegalArgumentException exception) {
            throw reader.malformed("has a run of unknown kind " + code);
        }
    }

    private int readFirst(RunKind kind, int length, int valueCount) {
        int first = reader.readVarInt();
        int last = kind == RunKind.RISING ? first + length - 1 : first;
        if (first < 0 || last < first || last >= valueCount) {
            throw reader.malformed("has a run reaching past the " + valueCount + " values it refers to");
        }
        return first;
    }
}
