/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer.model;

import ac.rook.core.PlaySession;
import ac.rook.protocol.world.dimension.Dimension;

import java.util.PriorityQueue;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;

// a vanilla client and a server that ticks, with the network between them, driving Rook on the headless platform.
// Everything random comes from the seed, so a run is the same each time
public final class VanillaClientModel {

    public static final long MILLIS = 1_000_000L;
    public static final long SECOND = 1_000_000_000L;

    static final long START = 60 * SECOND;

    private final PlaySession session;
    private final Random random;
    private final PriorityQueue<Event> events = new PriorityQueue<>();
    private final Link link;
    private final Frames frames;
    private final Server server;
    private long sequence;
    private long now;

    public VanillaClientModel(PlaySession session, long seed) {
        this.session = session;
        this.random = new Random(seed);
        this.link = new Link(random);
        this.frames = new Frames(this, random);
        this.server = new Server(this, session, random);
    }

    public VanillaClientModel randomised() {
        frames.randomised();
        link.latency((long) (random.nextDouble() * 300 * MILLIS), (long) (random.nextDouble() * 300 * MILLIS), (long)
                (random.nextDouble() * 40 * MILLIS));
        return this;
    }

    public VanillaClientModel fps(double fps) {
        frames.fps(fps);
        return this;
    }

    // a timer cheat's factor on the client's clock, by the seconds since the login
    public VanillaClientModel timer(DoubleUnaryOperator speed) {
        frames.speed(speed);
        return this;
    }

    public VanillaClientModel extraTicks(int everyFrames, int ticks) {
        frames.extraTicks(everyFrames, ticks);
        return this;
    }

    // another plugin pings around every server tick, and Rook sends none of its own
    public VanillaClientModel externalPinger() {
        server.externalPinger();
        return this;
    }

    public void rate(long at, float rate, boolean frozen) {
        at(START + at, () -> server.rate(rate, frozen));
    }

    public void step(long at, int steps) {
        at(START + at, () -> server.step(steps));
    }

    public void respawn(long at, Dimension dimension) {
        at(START + at, () -> server.respawn(dimension));
    }

    public void stall(long at, long length) {
        frames.stall(START + at, START + at + length);
    }

    // the packets of one frame take this long, and it handles those that arrive meanwhile as well
    public void slowPackets(long at, long length) {
        frames.slowPackets(START + at, START + at + length);
    }

    public void uplinkStall(long at, long length) {
        link.uplinkStall(START + at, START + at + length);
    }

    public void downlinkStall(long at, long length) {
        link.downlinkStall(START + at, START + at + length);
    }

    public void latencyStep(long at, long downlinkBy, long uplinkBy) {
        at(START + at, () -> link.stepped(downlinkBy, uplinkBy));
    }

    public void runs(long length) {
        at(START, server::login);
        at(START + MILLIS, server::tick);
        frames.start(START);
        long end = START + length;
        while (!events.isEmpty() && events.peek().nanos() < end) {
            Event next = events.poll();
            now = next.nanos();
            next.action().run();
        }
    }

    void at(long nanos, Runnable action) {
        events.add(new Event(nanos, ++sequence, action));
    }

    long now() {
        return now;
    }

    double elapsedSeconds(long nanos) {
        return (nanos - START) / (double) SECOND;
    }

    Link link() {
        return link;
    }

    // what the client sends at sent reaches Rook when the link delivers it
    void toServer(long sent, Consumer<PlaySession> packet) {
        long arrives = link.toServer(sent);
        at(arrives, () -> {
            session.advanceTo(arrives);
            packet.accept(session);
        });
    }

    private record Event(long nanos, long order, Runnable action) implements Comparable<Event> {

        @Override
        public int compareTo(Event other) {
            int byTime = Long.compare(nanos, other.nanos);
            return byTime != 0 ? byTime : Long.compare(order, other.order);
        }
    }
}
