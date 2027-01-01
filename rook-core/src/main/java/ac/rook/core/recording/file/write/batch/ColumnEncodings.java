/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write.batch;

import java.util.Arrays;

// the encoding that got the columns of each schema smallest. Comparing them compresses a column three times, so it is
// done again only once in a while
final class ColumnEncodings {

    static final int UNKNOWN = -1;

    private static final int BATCHES = 16;

    private Smallest[] bySchema = new Smallest[0];

    int find(int schema, int width) {
        Smallest smallest = schema < bySchema.length ? bySchema[schema] : null;
        if (smallest == null || smallest.width != width || smallest.batchesLeft == 0) {
            return UNKNOWN;
        }
        smallest.batchesLeft--;
        return smallest.encoding;
    }

    void put(int schema, int width, int encoding) {
        if (schema >= bySchema.length) {
            bySchema = Arrays.copyOf(bySchema, schema + 1);
        }
        bySchema[schema] = new Smallest(width, encoding);
    }

    private static final class Smallest {

        private final int width;
        private final int encoding;
        private int batchesLeft = BATCHES - 1;

        Smallest(int width, int encoding) {
            this.width = width;
            this.encoding = encoding;
        }
    }
}
