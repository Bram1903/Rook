/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.row;

import ac.rook.core.recording.event.EventType;

import java.util.Arrays;

// the descriptions of the rows of one recording, so a row only has a number. The player's thread adds them, and the
// writer's thread only reads the numbers of a block that was handed to it
public final class Descriptions {

    private static final int FLAG_COMBINATIONS = 1 << 6;

    private final int[] lastByFlags = new int[FLAG_COMBINATIONS];
    private volatile Description[] all = new Description[16];
    private int count;

    int packet(int flags, byte[] phase, byte[] origin) {
        Description[] current = all;
        int last = lastByFlags[flags & FLAG_COMBINATIONS - 1];
        if (current[last] instanceof Description.Packet packet && packet.matches(flags, phase, origin)) {
            return last;
        }
        for (int number = 0; number < count; number++) {
            if (current[number] instanceof Description.Packet packet && packet.matches(flags, phase, origin)) {
                lastByFlags[flags & FLAG_COMBINATIONS - 1] = number;
                return number;
            }
        }
        lastByFlags[flags & FLAG_COMBINATIONS - 1] = count;
        return add(Description.Packet.of(flags, phase, origin));
    }

    int event(EventType<?> type) {
        Description[] current = all;
        for (int number = 0; number < count; number++) {
            if (current[number] instanceof Description.Event event && event.matches(type)) {
                return number;
            }
        }
        return add(new Description.Event(type));
    }

    byte[] bytes(int number) {
        return all[number].bytes();
    }

    private int add(Description description) {
        if (count == all.length) {
            all = Arrays.copyOf(all, count * 2);
        }
        all[count] = description;
        return count++;
    }
}
