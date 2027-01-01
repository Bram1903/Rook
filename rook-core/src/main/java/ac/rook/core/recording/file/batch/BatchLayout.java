/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.batch;

// a batch is its codec, its raw length, its head and then, compressed, the lengths of these streams, the heads of its
// columns, the streams, and for each column its lengths where they vary and its bytes
public final class BatchLayout {

    // the schema of each event, the times of clientbound packets, all other times, the serials, the payloads
    public static final int STREAMS = 5;

    // a value of this size is a payload with a number: 0 for a new one, else the number of the earlier one plus 1
    public static final int MIN_PAYLOAD_BYTES = 256;

    // the width of a column whose rows differ in length. A width is written plus 1, so this is 0 in the file
    public static final int VARYING = -1;

    // instead of the length of a row plus 1, for a payload the file has already
    public static final int REPEATED = 0;

    private BatchLayout() {}
}
