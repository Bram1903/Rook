/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording;

import ac.rook.core.recording.file.batch.BatchMark;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedEvent;
import ac.rook.core.replay.recording.entry.RecordedPacket;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.function.Consumer;

// on one thread at a time
public interface RecordingSource extends AutoCloseable {

    RecordingInfo info();

    RecordingDamage damage() throws IOException;

    boolean damagedBefore(PacketPlace place);

    RecordingCursor open();

    RecordingCursor open(PacketPlace from);

    List<RecordedPacket> packets(SortedSet<PacketPlace> places) throws IOException;

    void events(Set<BatchMark> marks, Consumer<RecordedEvent> events) throws IOException;

    @Override
    void close() throws IOException;
}
