/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.packet;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import org.jspecify.annotations.Nullable;

public final class CurrentPacket {
    private static final VarIntCodec VAR_INT = new VarIntCodec();
    private static final int NO_ID = -1;
    private static final byte LONGER = -1;

    private final Buffer replacement;
    private PacketFlow flow = PacketFlow.CLIENTBOUND;
    private Buffer bytes;
    private int start;
    private int fieldsStart;
    private int end;
    private int id = NO_ID;
    private int table;
    private @Nullable PacketType<?> type;
    private long nanos;
    private long serial;
    private Origin origin = Origin.SERVER;
    private @Nullable SentPacket sent;
    private Outcome outcome = Outcome.UNCHANGED;
    private int changedLength;

    public CurrentPacket(Buffer replacement) {
        this.replacement = replacement;
        this.bytes = replacement;
    }

    public CurrentPacket point(PacketFlow flow, Buffer bytes, long nanos) {
        this.nanos = nanos;
        return point(flow, bytes, 0, bytes.length());
    }

    public CurrentPacket point(PacketFlow flow, Buffer bytes, int start, int end) {
        this.flow = flow;
        this.bytes = bytes;
        this.start = start;
        this.end = end;
        readId();
        this.type = null;
        this.outcome = Outcome.UNCHANGED;
        return this;
    }

    // a packet with no listener is not decoded, and the position has already read its id
    public void pointUnread(PacketFlow flow, Buffer bytes, int id) {
        this.flow = flow;
        this.bytes = bytes;
        this.start = 0;
        this.end = bytes.length();
        this.id = id;
    }

    private void readId() {
        byte first = start < end ? bytes.byteAt(start) : LONGER;
        if (first >= 0) {
            id = first;
            fieldsStart = start + 1;
        } else {
            fieldsStart = VAR_INT.skip(bytes, start, end);
            id = fieldsStart < 0 ? NO_ID : (int) VAR_INT.decode(bytes, start);
        }
    }

    public void number(long serial, Origin origin, @Nullable SentPacket sent) {
        this.serial = serial;
        this.origin = origin;
        this.sent = sent;
    }

    public void type(@Nullable PacketType<?> type, int table) {
        this.type = type;
        this.table = table;
    }

    public boolean identified() {
        return id != NO_ID;
    }

    public PacketFlow flow() {
        return flow;
    }

    public int id() {
        return id;
    }

    public int table() {
        return table;
    }

    public @Nullable PacketType<?> type() {
        return type;
    }

    public Buffer bytes() {
        return bytes;
    }

    public int start() {
        return start;
    }

    public int fieldsStart() {
        return fieldsStart;
    }

    public int end() {
        return end;
    }

    public long nanos() {
        return nanos;
    }

    public long serial() {
        return serial;
    }

    public Origin origin() {
        return origin;
    }

    public @Nullable SentPacket sent() {
        return sent;
    }

    public Outcome outcome() {
        return outcome;
    }

    public boolean cancelled() {
        return outcome == Outcome.CANCELLED;
    }

    public boolean changed() {
        return outcome == Outcome.CHANGED;
    }

    public void outcome(Outcome outcome) {
        this.outcome = outcome;
    }

    public Buffer replacement() {
        return replacement;
    }

    public void change(int length) {
        outcome = Outcome.CHANGED;
        changedLength = length;
    }

    public Buffer outgoing() {
        return changed() ? replacement : bytes;
    }

    public int outgoingStart() {
        return changed() ? 0 : start;
    }

    public int outgoingLength() {
        return changed() ? changedLength : end - start;
    }

    public byte[] copyOutgoing() {
        return outgoing().copy(outgoingStart(), outgoingLength());
    }
}
