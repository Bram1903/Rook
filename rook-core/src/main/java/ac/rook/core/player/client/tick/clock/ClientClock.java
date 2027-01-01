/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.clock;

import ac.rook.core.player.client.tick.clock.speed.FastClock;
import ac.rook.core.player.client.tick.clock.speed.SlowClock;
import ac.rook.core.player.client.tick.rate.TickRate;
import org.jspecify.annotations.Nullable;

// the client's clock, bounded from both sides by the pings it received and the ticks it ended. Nothing resets it, as a
// load, a respawn and lag are real time
public final class ClientClock {

    private final TickRate rate;
    private final PongGroups groups = new PongGroups();
    private final RecentIntervals intervals = new RecentIntervals();
    private final MaxTicks fast = new MaxTicks();
    private final MinTicks slow = new MinTicks();
    private final MissingTicks missing = new MissingTicks();

    public ClientClock(TickRate rate) {
        this.rate = rate;
    }

    public void login(long nanos) {
        groups.login(nanos);
        slow.login();
        missing.login();
    }

    public void startConfiguration() {
        missing.startConfiguration();
    }

    public void pong(long pingSent, long now) {
        intervals.add(rate.minInterval(), rate.maxInterval());
        slow.pong();
        missing.pong(pingSent, now);
        if (groups.pong(pingSent, now)) {
            intervals.nextGroup(rate.minInterval(), rate.maxInterval());
            slow.nextGroup(groups, intervals.min(), intervals.max());
        }
    }

    public void tickEnd(long nanos) {
        intervals.add(rate.minInterval(), rate.maxInterval());
        groups.tickEnd();
        missing.tickEnd();
        slow.tickEnd();
        fast.tickEnd(nanos, groups, intervals.min(), intervals.max());
    }

    // how long the client has responded to pings and ended no tick
    public long missingAge(long nanos) {
        return missing.age(nanos, rate.maxInterval());
    }

    public @Nullable FastClock fastClock() {
        return fast.fastClock();
    }

    public @Nullable SlowClock slowClock() {
        return slow.slowClock();
    }
}
