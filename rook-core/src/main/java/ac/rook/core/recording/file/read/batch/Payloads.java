/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.read.batch;

import ac.rook.core.recording.file.batch.IndexedBatch;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

// the payloads used last. Any other is read again from the batch that has it
final class Payloads {

    private final List<IndexedBatch> batches;
    private final BatchSource source;
    private final long maxBytes;
    private final LinkedHashMap<Long, byte[]> recent = new LinkedHashMap<>(16, 0.75F, true);
    private long bytes;

    Payloads(List<IndexedBatch> batches, BatchSource source, long maxBytes) {
        this.batches = batches;
        this.source = source;
        this.maxBytes = maxBytes;
    }

    void add(long number, byte[] payload) {
        byte[] previous = recent.put(number, payload);
        bytes += payload.length - (previous != null ? previous.length : 0);
        Iterator<byte[]> oldest = recent.values().iterator();
        while (bytes > maxBytes && recent.size() > 1) {
            bytes -= oldest.next().length;
            oldest.remove();
        }
    }

    byte @Nullable [] get(long number) throws IOException {
        byte[] payload = recent.get(number);
        return payload != null ? payload : readAgain(number);
    }

    private byte @Nullable [] readAgain(long number) throws IOException {
        IndexedBatch batch = batchOf(number);
        if (batch == null) {
            return null;
        }
        byte[] found = null;
        Batch events = source.batch(batch.start());
        while (events != null && events.next()) {
            if (events.hasNewPayload()) {
                byte[] payload = events.values().bytes(events.values().left());
                add(events.payload(), payload);
                found = events.payload() == number ? payload : found;
            }
        }
        return found;
    }

    private @Nullable IndexedBatch batchOf(long number) {
        int low = 0;
        int high = batches.size() - 1;
        while (low <= high) {
            int middle = low + high >>> 1;
            if (batches.get(middle).header().firstPayload() <= number) {
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return high >= 0 ? batches.get(high) : null;
    }

    interface BatchSource {

        @Nullable
        Batch batch(long start) throws IOException;
    }
}
