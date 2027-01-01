/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.replay.recording.RecordingCursor;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

final class BatchCursor implements RecordingCursor {

    private final RecentBatches batches;
    private final ClientPackets packets;
    private BatchPlace place;

    BatchCursor(RecentBatches batches, ClientPackets packets, BatchPlace place) {
        this.batches = batches;
        this.packets = packets;
        this.place = place;
    }

    @Override
    public Optional<RecordedPacket> next() throws IOException {
        while (batches.has(place.batch())) {
            BatchPlace at = place;
            List<FileRecord> records = batches.records(at.batch());
            if (at.record() >= records.size()) {
                place = at.nextBatch();
                continue;
            }
            place = at.next();
            FileRecord record = records.get(at.record());
            Optional<RecordedPacket> packet = packets.packet(at, record);
            if (packet.isPresent() && !ClientPackets.isReplaced(record, following())) {
                return packet;
            }
        }
        return Optional.empty();
    }

    @Override
    public PacketPlace place() {
        return place;
    }

    private Optional<FileRecord> following() throws IOException {
        List<FileRecord> records = batches.records(place.batch());
        if (place.record() < records.size()) {
            return Optional.of(records.get(place.record()));
        }
        int next = place.batch() + 1;
        return batches.has(next) ? batches.records(next).stream().findFirst() : Optional.empty();
    }
}
