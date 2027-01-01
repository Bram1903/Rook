/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

import lombok.Getter;

// Minecraft.runTick handles the packets waiting before it runs its ticks, so two pongs with a tick end between them
// were received in different frames. A group is the pongs after a tick end up to the next one, and holds when the
// newest ping they name was sent
final class PongGroups {

    static final long NONE = Long.MIN_VALUE;

    private static final int GROUPS = 4;

    private final long[] sent = {NONE, NONE, NONE, NONE};

    @Getter
    private long opened = NONE;

    private boolean ticked = true;

    // ClientPacketListener.handleLogin sets the level the first tick end comes from, so the login packet is a group
    // whose ping was sent when it left, and which no pong opened
    void login(long nanos) {
        if (nanos > sent[0]) {
            shift(nanos);
        }
        opened = NONE;
        ticked = false;
    }

    boolean pong(long pingSent, long received) {
        if (pingSent <= sent[0]) {
            return false;
        }
        if (!ticked) {
            sent[0] = pingSent;
            return false;
        }
        shift(pingSent);
        opened = received;
        ticked = false;
        return true;
    }

    void tickEnd() {
        ticked = true;
    }

    long sent(int back) {
        return sent[back];
    }

    private void shift(long pingSent) {
        System.arraycopy(sent, 0, sent, 1, GROUPS - 1);
        sent[0] = pingSent;
    }
}
