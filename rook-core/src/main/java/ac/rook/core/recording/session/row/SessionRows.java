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
import ac.rook.core.recording.row.RowBlock;
import ac.rook.core.recording.session.summary.SessionEntries;
import ac.rook.core.recording.writer.RecordingWriter;
import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.event.recording.UnreadablePacket;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.SequencedMap;
import java.util.function.BooleanSupplier;

// the rows of a session: queued until its player joins, then in the blocks of its file. What adds one returns false
// where the writer is too far behind to take it
public final class SessionRows {

    private final SessionBlocks blocks;
    private final LargePackets largePackets = new LargePackets();
    private @Nullable QueuedRows queued;

    public SessionRows(RecordingWriter writer, BooleanSupplier requested) {
        this.blocks = new SessionBlocks(writer, requested);
    }

    public void start() {
        queued = new QueuedRows();
    }

    // of the packets of the server while they were queued
    public int serverLeftOut() {
        return queued != null ? queued.serverLeftOut() : 0;
    }

    public boolean open(Path path, FileRecord.Header header, PacketNames names) {
        blocks.open(path, header, names);
        QueuedRows before = queued;
        queued = null;
        return before == null || write(before, header.nanos());
    }

    public boolean packet(RecordedPacket packet, byte[] phase, byte[] origin, int flags) {
        boolean redacted = (flags & FileRecord.Packet.REDACTED) != 0;
        int length = redacted ? 0 : packet.length();
        if (queued != null) {
            QueuedRows.Sender sender = sender(packet, flags, length);
            if (queued.takes(sender, length)) {
                byte[] bytes = new byte[length];
                if (!redacted) {
                    packet.copyTo(bytes, 0);
                }
                queued.packet(
                        sender, new QueuedRows.Packet(packet.nanos(), flags, phase, packet.serial(), origin, bytes));
            }
            return true;
        }
        largePackets.count(packet.type(), length);
        int at = blocks.packet(packet.nanos(), flags, phase, packet.serial(), origin, length);
        if (at != RowBlock.DOES_NOT_FIT && length > 0) {
            packet.copyTo(blocks.bytes(), at);
        }
        return at != RowBlock.DOES_NOT_FIT;
    }

    public boolean changed(RecordedPacket packet, byte[] phase, byte[] origin, int flags) {
        int changed = flags | FileRecord.Packet.CHANGED;
        int length = packet.changedLength();
        if (queued != null) {
            QueuedRows.Sender sender = sender(packet, changed, length);
            if (queued.takes(sender, length)) {
                byte[] bytes = new byte[length];
                packet.copyChangedTo(bytes, 0);
                queued.packet(
                        sender, new QueuedRows.Packet(packet.nanos(), changed, phase, packet.serial(), origin, bytes));
            }
            return true;
        }
        int at = blocks.packet(packet.nanos(), changed, phase, packet.serial(), origin, length);
        if (at != RowBlock.DOES_NOT_FIT) {
            packet.copyChangedTo(blocks.bytes(), at);
        }
        return at != RowBlock.DOES_NOT_FIT;
    }

    public boolean unreadable(UnreadablePacket packet, byte[] bytes, byte[] phase, byte[] origin) {
        boolean clientbound = packet.flow() == PacketFlow.CLIENTBOUND;
        int flags = FileRecord.Packet.UNREADABLE
                | (bytes.length == 0 ? FileRecord.Packet.REDACTED : 0)
                | (clientbound ? FileRecord.Packet.CLIENTBOUND : 0);
        QueuedRows.Packet row = new QueuedRows.Packet(packet.nanos(), flags, phase, packet.serial(), origin, bytes);
        if (queued == null) {
            return write(row);
        }
        QueuedRows.Sender sender = QueuedRows.Sender.of(clientbound, false, bytes.length);
        if (queued.takes(sender, bytes.length)) {
            queued.packet(sender, row);
        }
        return true;
    }

    public <E> boolean event(long nanos, EventType<E> type, E event) {
        if (queued == null) {
            return blocks.event(nanos, type, event);
        }
        queued.event(nanos, type, event);
        return true;
    }

    public void end(FileRecord.End end, Runnable whenClosed) {
        blocks.end(end, whenClosed);
    }

    public void clear() {
        queued = null;
        blocks.clear();
    }

    public Path path() {
        return blocks.path();
    }

    public long written() {
        return blocks.written();
    }

    public long openedNanos() {
        return blocks.openedNanos();
    }

    public @Nullable String limitReached(long nanos, long lastDetectionNanos) {
        return blocks.limitReached(nanos, lastDetectionNanos);
    }

    public String mostly() {
        return largePackets.largest();
    }

    private static QueuedRows.Sender sender(RecordedPacket packet, int flags, int length) {
        boolean clientbound = (flags & FileRecord.Packet.CLIENTBOUND) != 0;
        return QueuedRows.Sender.of(
                clientbound, Phase.CONFIGURATION.equals(packet.type().phase()), length);
    }

    private boolean write(QueuedRows before, long nanos) {
        for (QueuedRows.Row row : before.rows()) {
            if (!write(row)) {
                return false;
            }
        }
        if (before.clientLeftOut() == 0 && before.serverLeftOut() == 0) {
            return true;
        }
        SequencedMap<String, String> note =
                SessionEntries.entries("left-out-client", Integer.toString(before.clientLeftOut()));
        note.put("left-out-server", Integer.toString(before.serverLeftOut()));
        return blocks.event(nanos, FileRecord.Note.TYPE, new FileRecord.Note(nanos, note));
    }

    private boolean write(QueuedRows.Row row) {
        return switch (row) {
            case QueuedRows.Packet packet -> write(packet);
            case QueuedRows.Event<?> event -> write(event);
        };
    }

    private boolean write(QueuedRows.Packet packet) {
        byte[] bytes = packet.bytes();
        int at = blocks.packet(
                packet.nanos(), packet.flags(), packet.phase(), packet.serial(), packet.origin(), bytes.length);
        if (at != RowBlock.DOES_NOT_FIT) {
            System.arraycopy(bytes, 0, blocks.bytes(), at, bytes.length);
        }
        return at != RowBlock.DOES_NOT_FIT;
    }

    private <E> boolean write(QueuedRows.Event<E> event) {
        return blocks.event(event.nanos(), event.type(), event.event());
    }
}
