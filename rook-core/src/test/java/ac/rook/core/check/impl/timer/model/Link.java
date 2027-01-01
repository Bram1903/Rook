/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

// the network both ways: a delay and a jitter each way, in order, and stalls that hold everything until they end
final class Link {

    private final Random random;
    private final ArrayDeque<Arrival> toClient = new ArrayDeque<>();
    private final List<long[]> downlinkStalls = new ArrayList<>();
    private final List<long[]> uplinkStalls = new ArrayList<>();
    private long downlink = 30 * VanillaClientModel.MILLIS;
    private long uplink = 30 * VanillaClientModel.MILLIS;
    private long jitter = 5 * VanillaClientModel.MILLIS;
    private long lastToClient;
    private long lastToServer;

    Link(Random random) {
        this.random = random;
    }

    void latency(long downlink, long uplink, long jitter) {
        this.downlink = downlink;
        this.uplink = uplink;
        this.jitter = jitter;
    }

    void stepped(long downlinkBy, long uplinkBy) {
        downlink = Math.max(0, downlink + downlinkBy);
        uplink = Math.max(0, uplink + uplinkBy);
    }

    long roundTrip() {
        return downlink + uplink;
    }

    void downlinkStall(long from, long until) {
        downlinkStalls.add(new long[] {from, until});
    }

    void uplinkStall(long from, long until) {
        uplinkStalls.add(new long[] {from, until});
    }

    void toClient(long sent, ToClient packet) {
        long arrives = Math.max(lastToClient, past(downlinkStalls, sent + downlink + spread()));
        lastToClient = arrives;
        toClient.add(new Arrival(arrives, packet));
    }

    // what reached the client by now, in the order it was sent
    void arrived(long now, Consumer<ToClient> handle) {
        while (!toClient.isEmpty() && toClient.peek().nanos() <= now) {
            handle.accept(toClient.poll().packet());
        }
    }

    // when what the client sends at sent reaches the server
    long toServer(long sent) {
        long arrives = Math.max(lastToServer, past(uplinkStalls, sent + uplink + spread()));
        lastToServer = arrives;
        return arrives;
    }

    private long spread() {
        return (long) (random.nextDouble() * jitter);
    }

    private static long past(List<long[]> stalls, long nanos) {
        for (long[] stall : stalls) {
            if (nanos >= stall[0] && nanos < stall[1]) {
                return stall[1];
            }
        }
        return nanos;
    }

    private record Arrival(long nanos, ToClient packet) {}
}
