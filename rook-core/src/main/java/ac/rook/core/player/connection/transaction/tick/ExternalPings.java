/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.tick;

// whether another plugin pings around every tick as Rook does: one ping ahead of the tick's packets and another behind
// them. It may handle the tick's start and end before Rook or after, so each ping may be on either side of them
final class ExternalPings {

    static final int SURROUNDED_TICKS = 20;

    private static final long NONE = -1;

    private boolean tickStarted;
    private boolean opened;
    private boolean closed;
    private boolean closesBeforeTheEnd;
    private long openedBy = NONE;
    private long lastPing = NONE;
    private long lastBeforeTick;
    private int pingsBetweenTicks;
    private int surroundedTicks;

    boolean surroundTick() {
        return surroundedTicks >= SURROUNDED_TICKS;
    }

    boolean leftOpen() {
        return closesBeforeTheEnd && !closed;
    }

    void ping(long serial) {
        lastPing = serial;
        if (!tickStarted) {
            pingsBetweenTicks++;
        } else if (!opened && serial == lastBeforeTick + 1) {
            opened = true;
            openedBy = serial;
        }
    }

    void serverTickStart() {
        if (tickStarted) {
            return;
        }
        tickStarted = true;
        int behindTheTick = closed ? 0 : 1;
        surroundedTicks =
                opened && pingsBetweenTicks >= behindTheTick ? Math.min(surroundedTicks + 1, SURROUNDED_TICKS) : 0;
        opened = pingsBetweenTicks > behindTheTick;
        openedBy = NONE;
        closesBeforeTheEnd = closed;
        closed = false;
    }

    // the last packet to the client before those of the tick
    void lastBeforeTick(long serial) {
        lastBeforeTick = serial;
    }

    void serverTickEnd(long lastSerial) {
        if (!tickStarted) {
            return;
        }
        tickStarted = false;
        closed = lastPing == lastSerial && lastPing > lastBeforeTick && lastPing != openedBy;
        pingsBetweenTicks = 0;
        if (!opened) {
            surroundedTicks = 0;
        }
    }
}
