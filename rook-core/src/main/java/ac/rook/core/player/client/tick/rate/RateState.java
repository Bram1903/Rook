/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.rate;

// what the server's ticking state packet set, as the client's TickRateManager holds it
record RateState(float tickRate, boolean frozen) {

    static final RateState DEFAULT = new RateState(TickRate.TICKS_PER_SECOND, false);

    // Minecraft.getTickTargetMillis reads the rate only while TickRateManager.runsNormally, which frozen is not
    long interval() {
        return frozen ? TickRate.DEFAULT_INTERVAL : rateInterval();
    }

    // TickRateManager.setTickRate, where a rate above 20 never speeds the client up
    long rateInterval() {
        return Math.max(
                TickRate.DEFAULT_INTERVAL, (long) ((double) TickRate.NANOS_PER_SECOND / Math.max(1.0F, tickRate)));
    }
}
