/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

// Minecraft.runTick handles the waiting packets and then runs its ticks, so a client that receives one ping after
// another ends ticks between them. A frozen one receives all of them at once
final class MissingTicks {

    private static final int MIN_ROUND_TRIPS = 2;
    private static final long NONE = Long.MIN_VALUE;

    private boolean playing;
    private long since = NONE;
    private long lastRoundTrip;
    private int roundTrips;

    void login() {
        playing = true;
        tickEnd();
    }

    void startConfiguration() {
        playing = false;
        tickEnd();
    }

    void tickEnd() {
        since = NONE;
        roundTrips = 0;
    }

    void pong(long pingSent, long received) {
        if (!playing) {
            return;
        }
        if (since == NONE) {
            since = received;
            lastRoundTrip = received;
        } else if (pingSent > lastRoundTrip) {
            lastRoundTrip = received;
            roundTrips++;
        }
    }

    long age(long nanos, long maxInterval) {
        return roundTrips < MIN_ROUND_TRIPS ? 0 : Math.max(0, nanos - since - maxInterval);
    }
}
