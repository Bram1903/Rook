/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.serial;

import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;

import java.util.Arrays;

final class TranslatorQueue {
    private static final int FIRST_SIZE = 4;

    private long[] serials = new long[FIRST_SIZE];
    private Origin[] origins = new Origin[FIRST_SIZE];
    private int size;
    private int taken;
    private boolean started;

    // netty takes one packet through every handler before the next, so what goes in from now on is a group apart
    void start() {
        started = true;
    }

    void add(CurrentPacket packet) {
        if (started) {
            started = false;
            size = 0;
            taken = 0;
        }
        if (size == serials.length) {
            serials = Arrays.copyOf(serials, size * 2);
            origins = Arrays.copyOf(origins, size * 2);
        }
        serials[size] = packet.serial();
        origins[size] = packet.origin();
        size++;
    }

    // a translator may make several packets of one, and what comes out past the last went in as the last
    boolean number(CurrentPacket packet) {
        if (size == 0) {
            return false;
        }
        int index = Math.min(taken, size - 1);
        taken = index + 1;
        packet.number(serials[index], origins[index], null);
        return true;
    }
}
