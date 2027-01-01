/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.serial;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

final class PacketRing {
    private static final long NONE = 0;
    // netty takes a packet from one position to the next within one call, so 16 leave room for its sends
    private static final int FIRST_SIZE = 16;
    private static final int MAX_SIZE = 4_096;
    private static final int LEADING_BYTES = 64;

    private final Transport transport;
    private Slot[] slots = slots(FIRST_SIZE);
    private int next;
    private int pending; // the newest packets, of which some may not have been forwarded or released yet

    PacketRing(Transport transport) {
        this.transport = transport;
    }

    void add(Object message, CurrentPacket packet) {
        forget(message);
        if (slots.length < MAX_SIZE && !released(slots[next])) {
            grow();
        }
        slots[next].set(message, packet, checksum(packet));
        next = (next + 1) & (slots.length - 1);
        pending = Math.min(pending + 1, slots.length);
    }

    boolean findMessage(Object message, CurrentPacket packet) {
        return found(sameMessage(message, packet), packet);
    }

    boolean findBytes(CurrentPacket packet) {
        return found(sameBytes(packet, checksum(packet)), packet);
    }

    // netty reuses a released buffer object, so an older packet with the same object was released
    @SuppressWarnings("ReferenceEquality")
    private void forget(Object message) {
        while (pending > 0 && released(back(pending))) {
            back(pending).message = null;
            pending--;
        }
        for (int back = 1; back <= pending; back++) {
            Slot slot = back(back);
            if (slot.message == message) {
                slot.message = null;
            }
        }
    }

    // 1 for the newest
    private Slot back(int packets) {
        return slots[(next - packets) & (slots.length - 1)];
    }

    private void grow() {
        int size = slots.length;
        Slot[] grown = slots(size * 2);
        System.arraycopy(slots, next, grown, 0, size - next);
        System.arraycopy(slots, 0, grown, size - next, next);
        slots = grown;
        next = size;
    }

    private static Slot[] slots(int size) {
        Slot[] slots = new Slot[size];
        Arrays.setAll(slots, _ -> new Slot());
        return slots;
    }

    private static boolean found(@Nullable Slot slot, CurrentPacket packet) {
        if (slot == null) {
            return false;
        }
        packet.number(slot.serial, slot.origin, slot.sent);
        slot.clear();
        return true;
    }

    // the newest first, since netty uses a buffer object again once it was released
    @SuppressWarnings("ReferenceEquality")
    private @Nullable Slot sameMessage(Object message, CurrentPacket packet) {
        for (int back = 1; back <= pending; back++) {
            Slot slot = back(back);
            if (slot.message == message && slot.sameShape(packet)) {
                return slot;
            }
        }
        return null;
    }

    // oldest first, as a copier forwards them in order. While an identical packet is retained, this may be its copy, so
    // nothing is found by these bytes, nor that packet later
    private @Nullable Slot sameBytes(CurrentPacket packet, int checksum) {
        Slot oldest = null;
        boolean retained = false;
        for (int back = slots.length; back > 0; back--) {
            Slot slot = back(back);
            if (slot.serial == NONE || slot.checksum != checksum || !slot.sameShape(packet)) {
                continue;
            }
            if (!released(slot)) {
                slot.copied = true;
                retained = true;
            } else if (oldest == null && !slot.copied) {
                oldest = slot;
            }
        }
        return retained ? null : oldest;
    }

    private boolean released(Slot slot) {
        Object message = slot.message;
        return message == null || transport.released(message);
    }

    private static int checksum(CurrentPacket packet) {
        Buffer bytes = packet.outgoing();
        int start = packet.outgoingStart();
        int limit = start + Math.min(packet.outgoingLength(), LEADING_BYTES);
        int checksum = 1;
        int index = start;
        for (; index + Long.BYTES <= limit; index += Long.BYTES) {
            checksum = 31 * checksum + Long.hashCode(bytes.longAt(index));
        }
        for (; index < limit; index++) {
            checksum = 31 * checksum + bytes.byteAt(index);
        }
        return checksum;
    }

    // one object for each packet, as arrays of each value would be read from memory one by one
    private static final class Slot {
        private @Nullable Object message;
        private long serial = NONE;
        private Origin origin = Origin.CLIENT;
        private @Nullable SentPacket sent;
        private int id;
        private int length;
        private int checksum;
        // a packet whose copy may already have passed, so its bytes no longer identify it
        private boolean copied;

        void set(Object message, CurrentPacket packet, int checksum) {
            this.message = message;
            this.serial = packet.serial();
            // storing a reference costs the collector a barrier, and these two rarely change
            if (origin != packet.origin()) {
                this.origin = packet.origin();
            }
            if (sent != packet.sent()) {
                this.sent = packet.sent();
            }
            this.id = packet.id();
            this.length = packet.outgoingLength();
            this.checksum = checksum;
            this.copied = false;
        }

        void clear() {
            message = null;
            serial = NONE;
            if (sent != null) {
                sent = null;
            }
        }

        boolean sameShape(CurrentPacket packet) {
            return id == packet.id() && length == packet.outgoingLength();
        }
    }
}
