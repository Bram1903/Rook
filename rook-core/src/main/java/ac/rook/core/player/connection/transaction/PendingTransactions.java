/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import lombok.Getter;

// every ping sent and not yet received, numbered from 1 in the order sent. A client receives in that order, so a pong
// receives its ping and every one still pending before it
final class PendingTransactions {

    static final long NONE = Long.MIN_VALUE;

    private int[] ids = new int[16];
    private boolean[] external = new boolean[16];
    private boolean[] required = new boolean[16];
    private long[] sent = new long[16];
    private int first;
    private int size;

    @Getter
    private long lastSent;

    @Getter
    private long lastReceived;

    @Getter
    private long viewSentAt = NONE;

    @Getter
    private boolean receivedExternal;

    @Getter
    private int missedPings;

    void sent(int id, boolean external, boolean required, long nanos) {
        if (size == ids.length) {
            grow();
        }
        int slot = slot(size);
        ids[slot] = id;
        this.external[slot] = external;
        this.required[slot] = required;
        sent[slot] = nanos;
        size++;
        lastSent++;
    }

    private void grow() {
        int[] grownIds = new int[ids.length * 2];
        boolean[] grownExternal = new boolean[ids.length * 2];
        boolean[] grownRequired = new boolean[ids.length * 2];
        long[] grownSent = new long[ids.length * 2];
        for (int index = 0; index < size; index++) {
            grownIds[index] = ids[slot(index)];
            grownExternal[index] = external[slot(index)];
            grownRequired[index] = required[slot(index)];
            grownSent[index] = sent[slot(index)];
        }
        ids = grownIds;
        external = grownExternal;
        required = grownRequired;
        sent = grownSent;
        first = 0;
    }

    private int slot(int index) {
        return (first + index) % ids.length;
    }

    boolean receive(int id) {
        int received = indexOf(id);
        if (received < 0) {
            return false;
        }
        missedPings = 0;
        for (int index = 0; index < received; index++) {
            missedPings += required[slot(index)] ? 1 : 0;
        }
        receivedExternal = external[slot(received)];
        viewSentAt = sent[slot(received)];
        first = slot(received + 1);
        size -= received + 1;
        lastReceived += received + 1;
        return true;
    }

    private int indexOf(int id) {
        for (int index = 0; index < size; index++) {
            if (ids[slot(index)] == id) {
                return index;
            }
        }
        return -1;
    }

    boolean allReceived() {
        return size == 0;
    }

    long oldestSent() {
        return size == 0 ? NONE : sent[first];
    }

    // Long.MIN_VALUE for one already received, Long.MAX_VALUE for one not sent yet
    long sentNanos(long number) {
        if (number <= lastReceived) {
            return Long.MIN_VALUE;
        }
        return number > lastSent ? Long.MAX_VALUE : sent[slot((int) (number - lastReceived - 1))];
    }
}
