/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.path.ConnectionPackets;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

final class RecorderPacket implements RecordedPacket {
    private static final int NOT_CHANGED = -1;

    private final ConnectionPackets packets;
    private final Buffer changedByRecorder = new Buffer();
    private final ProtocolUser user;
    private @Nullable CurrentPacket current;
    private @Nullable Thread thread;
    private @Nullable Packet read;
    private int encodedChanges = NOT_CHANGED;
    private int encodedLength;

    RecorderPacket(ConnectionPackets packets, ProtocolUser user) {
        this.packets = packets;
        this.user = user;
    }

    void point(CurrentPacket packet) {
        current = packet;
    }

    void open() {
        this.thread = Thread.currentThread();
    }

    void close() {
        thread = null;
        Packet decoded = read;
        if (decoded != null) {
            decoded.values().close();
            read = null;
        }
        encodedChanges = NOT_CHANGED;
    }

    PacketType<?> packetType() {
        return Objects.requireNonNull(packet().type());
    }

    @Override
    public PacketType<?> type() {
        check();
        return packetType();
    }

    @Override
    public int length() {
        check();
        return encoded() ? encodedLength : packet().end() - packet().start();
    }

    @Override
    public void copyTo(byte[] destination, int offset) {
        check();
        if (encoded()) {
            changedByRecorder.bytesAt(0, destination, offset, encodedLength);
        } else {
            int start = packet().start();
            packet().bytes().bytesAt(start, destination, offset, packet().end() - start);
        }
    }

    @Override
    public int changedLength() {
        check();
        return packet().changed() ? packet().outgoingLength() : NOT_CHANGED;
    }

    @Override
    public void copyChangedTo(byte[] destination, int offset) {
        check();
        if (!packet().changed()) {
            throw new IllegalStateException("No listener changed the recorded " + packetType());
        }
        packet().outgoing().bytesAt(0, destination, offset, packet().outgoingLength());
    }

    @SuppressWarnings("unchecked")
    @Override
    public <P extends Packet> P read(PacketType<P> type) {
        check();
        if (!type.equals(packetType())) {
            throw new IllegalArgumentException("Failed to read " + packetType() + " as " + type);
        }
        Packet decoded = read;
        if (decoded == null) {
            decoded = packets.of(packet());
            decoded.values().read(packet().bytes(), packet().fieldsStart(), packet().end());
            decoded.values().open(true);
            read = decoded;
        }
        return (P) decoded;
    }

    private boolean encoded() {
        Packet decoded = read;
        if (decoded == null || !decoded.values().changed()) {
            return false;
        }
        FieldValues values = decoded.values();
        if (encodedChanges != values.changes()) {
            int idLength = packet().fieldsStart() - packet().start();
            changedByRecorder.putBytes(0, packet().bytes(), packet().start(), idLength);
            encodedLength = values.encode(changedByRecorder, idLength);
            encodedChanges = values.changes();
        }
        return true;
    }

    @Override
    public boolean cancelled() {
        check();
        return packet().cancelled();
    }

    @Override
    public ProtocolUser user() {
        check();
        return user;
    }

    @Override
    public Origin origin() {
        check();
        return packet().origin();
    }

    @Override
    public long serial() {
        check();
        return packet().serial();
    }

    @Override
    public long nanos() {
        check();
        return packet().nanos();
    }

    private CurrentPacket packet() {
        return Objects.requireNonNull(current);
    }

    private void check() {
        assert thread == Thread.currentThread() : "A recorded packet was used outside of its recorder";
    }
}
