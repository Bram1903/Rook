/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel.server;

import java.util.function.LongPredicate;

public final class WaitingTicks {

    private final TickSerials holds = new TickSerials();
    private final TickSerials cancelled = new TickSerials();
    private final TickSerials offGround = new TickSerials();

    public boolean startedThisTick() {
        return holds.size() > 0 && holds.end(holds.size() - 1) == TickSerials.OPEN;
    }

    public void startHold(long serial) {
        if (!startedThisTick()) {
            holds.add(serial);
        }
    }

    public void cancel(long serial) {
        cancelled.add(serial);
    }

    public void clearGround(long serial) {
        offGround.add(serial);
    }

    public void tickEnd(long serial) {
        holds.end(serial);
        cancelled.end(serial);
        offGround.end(serial);
    }

    public boolean empty() {
        return holds.size() == 0 && cancelled.size() == 0 && offGround.size() == 0;
    }

    // a tick is over at the server's position at its end or any later packet, as a plugin between may cancel the end
    boolean finishHolds(long serial) {
        int before = holds.size();
        while (holds.size() > 0 && holds.end(0) <= serial) {
            holds.remove(0);
        }
        return holds.size() < before;
    }

    // fromHold cancelled a packet of a finished tick that still waits in the hold. One that has not arrived stays while
    // its tick's end is in hand, as a plugin between may have put it behind the end, and is forgotten at any later
    // packet
    void cancelFinished(long serial, LongPredicate fromHold) {
        int index = 0;
        while (index < cancelled.size()) {
            long end = cancelled.end(index);
            if (end <= serial && (fromHold.test(cancelled.serial(index)) || end < serial)) {
                cancelled.remove(index);
            } else {
                index++;
            }
        }
        while (offGround.size() > 0 && offGround.end(0) < serial) {
            offGround.remove(0);
        }
    }

    boolean removeCancelled(long serial) {
        return remove(cancelled, serial);
    }

    boolean removeClearedGround(long serial) {
        return remove(offGround, serial);
    }

    boolean started(long serial) {
        return holds.size() > 0 && holds.serial(0) <= serial;
    }

    void clear() {
        holds.clear();
        cancelled.clear();
        offGround.clear();
    }

    private static boolean remove(TickSerials serials, long serial) {
        int index = serials.indexOf(serial);
        if (index < 0) {
            return false;
        }
        serials.remove(index);
        return true;
    }
}
