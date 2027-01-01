/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.hold;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.type.PacketFlow;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

final class WaitingPackets {
    private static final int FIRST_CAPACITY = 16;
    private static final int KEPT_BYTES = 1 << 16;

    private final PacketFlow flow;
    private Buffer bytes = new Buffer();
    private int[] starts = new int[0];
    private int[] lengths = new int[0];
    private long[] serials = new long[0];
    private Origin[] origins = new Origin[0];
    private @Nullable SentPacket[] sends = new SentPacket[0];
    private boolean[] dropped = new boolean[0];
    private int bytesEnd;
    private int first;
    private int released;
    private int count;

    WaitingPackets(PacketFlow flow) {
        this.flow = flow;
    }

    void add(CurrentPacket packet) {
        if (count == serials.length) {
            grow();
        }
        int length = packet.outgoingLength();
        bytes.putBytes(bytesEnd, packet.outgoing(), packet.outgoingStart(), length);
        starts[count] = bytesEnd;
        lengths[count] = length;
        serials[count] = packet.serial();
        origins[count] = packet.origin();
        sends[count] = packet.sent();
        dropped[count] = false;
        bytesEnd += length;
        count++;
    }

    int bytes() {
        return bytesEnd;
    }

    boolean waiting() {
        return first < count;
    }

    void releaseAll() {
        released = count;
    }

    boolean hasReleased() {
        return first < released;
    }

    boolean next(CurrentPacket packet) {
        int index = first++;
        packet.point(flow, bytes, starts[index], starts[index] + lengths[index]);
        packet.number(serials[index], origins[index], sends[index]);
        return !dropped[index];
    }

    boolean cancel(long serial) {
        for (int index = released; index < count; index++) {
            if (serials[index] == serial) {
                dropped[index] = true;
                return true;
            }
        }
        return false;
    }

    void compact() {
        if (first == count) {
            clear();
            return;
        }
        if (first == 0) {
            return;
        }
        int remaining = count - first;
        int from = starts[first];
        bytes.putBytes(0, bytes, from, bytesEnd - from);
        for (int index = 0; index < remaining; index++) {
            starts[index] = starts[first + index] - from;
        }
        System.arraycopy(lengths, first, lengths, 0, remaining);
        System.arraycopy(serials, first, serials, 0, remaining);
        System.arraycopy(origins, first, origins, 0, remaining);
        System.arraycopy(sends, first, sends, 0, remaining);
        System.arraycopy(dropped, first, dropped, 0, remaining);
        Arrays.fill(sends, remaining, count, null);
        bytesEnd -= from;
        released -= first;
        count = remaining;
        first = 0;
    }

    void clear() {
        Arrays.fill(sends, 0, count, null);
        if (bytesEnd > KEPT_BYTES) {
            bytes = new Buffer();
        }
        bytesEnd = 0;
        first = 0;
        released = 0;
        count = 0;
    }

    private void grow() {
        int capacity = Math.max(FIRST_CAPACITY, serials.length * 2);
        starts = Arrays.copyOf(starts, capacity);
        lengths = Arrays.copyOf(lengths, capacity);
        serials = Arrays.copyOf(serials, capacity);
        origins = Arrays.copyOf(origins, capacity);
        sends = Arrays.copyOf(sends, capacity);
        dropped = Arrays.copyOf(dropped, capacity);
    }
}
