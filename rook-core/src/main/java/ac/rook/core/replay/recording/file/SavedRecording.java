/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.batch.BatchHeader;
import ac.rook.core.recording.file.batch.BatchMark;
import ac.rook.core.recording.file.read.RecordingFile;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.replay.recording.MemoryLimit;
import ac.rook.core.replay.recording.RecordingCursor;
import ac.rook.core.replay.recording.RecordingDamage;
import ac.rook.core.replay.recording.RecordingInfo;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedEvent;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.packet.codec.PacketCodec;
import lombok.Getter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.function.Consumer;

public final class SavedRecording implements RecordingSource {

    private static final long MAX_LOADED_BYTES = 256L << 20;
    private static final long MAX_EVENT_BYTES = 256L << 20;

    @Getter
    private final RecordingInfo info;

    private final RecordingFile file;
    private final ClientPackets packets;

    private SavedRecording(RecordingInfo info, RecordingFile file, PacketCodec codec) {
        this.info = info;
        this.file = file;
        this.packets = new ClientPackets(codec.data(info.release()));
    }

    public static SavedRecording open(Path path, RecordingReader reader, PacketCodec codec) throws IOException {
        RecordingFile file = reader.open(path);
        try {
            return new SavedRecording(new RecordingHeader(file.header()).info(), file, codec);
        } catch (IOException | RuntimeException failure) {
            file.close();
            throw failure;
        }
    }

    @Override
    public RecordingDamage damage() throws IOException {
        return new RecordingDamage(!file.closed(), file.damagedNanos());
    }

    @Override
    public boolean damagedBefore(PacketPlace place) {
        return file.damagedBefore(((BatchPlace) place).batch());
    }

    @Override
    public RecordingCursor open() {
        return open(BatchPlace.START);
    }

    @Override
    public RecordingCursor open(PacketPlace from) {
        return new BatchCursor(new RecentBatches(file), packets, (BatchPlace) from);
    }

    @Override
    public List<RecordedPacket> packets(SortedSet<PacketPlace> places) throws IOException {
        RecentBatches batches = new RecentBatches(file);
        MemoryLimit limit = new MemoryLimit(MAX_LOADED_BYTES);
        List<RecordedPacket> found = new ArrayList<>();
        for (PacketPlace each : places) {
            BatchPlace place = (BatchPlace) each;
            FileRecord record = batches.records(place.batch()).get(place.record());
            Optional<RecordedPacket> packet = packets.packet(place, record);
            if (packet.isPresent()) {
                limit.add(packet.get().memory());
                found.add(packet.get());
            }
        }
        return found;
    }

    @Override
    public void events(Set<BatchMark> marks, Consumer<RecordedEvent> events) throws IOException {
        MemoryLimit limit = new MemoryLimit(MAX_EVENT_BYTES);
        for (int batch = 0; batch < file.batches(); batch++) {
            BatchHeader header = file.header(batch);
            if (marks.stream().noneMatch(header::has)) {
                continue;
            }
            for (FileRecord record : file.records(batch)) {
                if (record instanceof FileRecord.Event event) {
                    RecordedEvent recorded = new RecordedEvent(event.nanos(), event.name(), event.fields());
                    limit.add(recorded.memory());
                    events.accept(recorded);
                }
            }
        }
    }

    @Override
    public void close() throws IOException {
        file.close();
    }
}
