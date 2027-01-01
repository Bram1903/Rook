/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.replay.recording.entry.PacketPlace;

record BatchPlace(int batch, int record) implements PacketPlace {

    static final BatchPlace START = new BatchPlace(0, 0);

    BatchPlace next() {
        return new BatchPlace(batch, record + 1);
    }

    BatchPlace nextBatch() {
        return new BatchPlace(batch + 1, 0);
    }

    @Override
    public int compareTo(PacketPlace other) {
        BatchPlace place = (BatchPlace) other;
        return batch != place.batch ? Integer.compare(batch, place.batch) : Integer.compare(record, place.record);
    }
}
