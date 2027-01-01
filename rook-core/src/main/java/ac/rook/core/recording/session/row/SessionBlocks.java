/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.row;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.PacketNames;
import ac.rook.core.recording.limit.SessionLimit;
import ac.rook.core.recording.row.Descriptions;
import ac.rook.core.recording.row.RowBlock;
import ac.rook.core.recording.writer.RecordingOutput;
import ac.rook.core.recording.writer.RecordingWriter;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

final class SessionBlocks {

    private static final long MAX_FILL_NANOS = TimeUnit.SECONDS.toNanos(5); // what a crash may lose

    private final RecordingWriter writer;
    private final BooleanSupplier requested;
    private final SessionLimit limit = new SessionLimit();
    private final Descriptions descriptions = new Descriptions();
    private RowBlock filling = new RowBlock(new byte[0], descriptions);
    private volatile @Nullable RecordingOutput output;

    @Getter(AccessLevel.PACKAGE)
    private volatile long openedNanos;

    SessionBlocks(RecordingWriter writer, BooleanSupplier requested) {
        this.writer = writer;
        this.requested = requested;
    }

    Path path() {
        return output.path();
    }

    long written() {
        RecordingOutput opened = output;
        return opened != null ? opened.written() : 0;
    }

    @Nullable
    String limitReached(long nanos, long lastDetectionNanos) {
        return limit.reached(nanos, lastDetectionNanos, openedNanos, output);
    }

    byte[] bytes() {
        return filling.bytes();
    }

    int packet(long nanos, int flags, byte[] phase, long serial, byte[] origin, int length) {
        handOverIfOld(nanos);
        int at = filling.packet(nanos, flags, phase, serial, origin, length);
        if (at != RowBlock.DOES_NOT_FIT || !handOver()) {
            return at;
        }
        return filling.packet(nanos, flags, phase, serial, origin, length);
    }

    <E> boolean event(long nanos, EventType<E> type, E event) {
        handOverIfOld(nanos);
        return filling.event(nanos, type, event) || handOver() && filling.event(nanos, type, event);
    }

    void open(Path path, FileRecord.Header header, PacketNames names) {
        output = writer.open(path, header, names);
        openedNanos = header.nanos();
        filling = new RowBlock(writer.blocks(), descriptions);
    }

    void end(FileRecord.End end, Runnable whenClosed) {
        output.end(filling, end, whenClosed);
        clear();
    }

    void clear() {
        filling = new RowBlock(new byte[0], descriptions);
    }

    private void handOverIfOld(long nanos) {
        if (output != null && !filling.isEmpty() && nanos - filling.firstNanos() >= MAX_FILL_NANOS) {
            handOver();
        }
    }

    private boolean handOver() {
        if (!output.write(filling, requested.getAsBoolean())) {
            return false;
        }
        filling = new RowBlock(writer.blocks(), descriptions);
        return true;
    }
}
