/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.order;

import ac.rook.core.replay.recording.RecordingCursor;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.Phase;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

// the packets in the order the client handled them: what the server sent up to a ping was handled as its pong left
public final class ClientOrder {

    private static final long MAX_WAIT_NANOS = TimeUnit.SECONDS.toNanos(5);
    private static final long MAX_WAITING_BYTES = 64L << 20;

    private final RecordingCursor cursor;
    private final Deque<RecordedPacket> inFlight = new ArrayDeque<>();
    private final Deque<RecordedPacket> handled = new ArrayDeque<>();
    private long nanos;
    private long queuedBytes;

    public ClientOrder(RecordingSource source) {
        this.cursor = source.open();
        this.nanos = source.info().startNanos();
    }

    public ClientOrder(RecordingSource source, OrderState state) throws IOException {
        this.cursor = source.open(state.next());
        this.nanos = state.nanos();

        source.packets(state.handled()).forEach(this::handle);
        source.packets(state.inFlight()).forEach(this::await);
    }

    public Optional<RecordedPacket> peek() throws IOException {
        while (handled.isEmpty()) {
            Optional<RecordedPacket> next = cursor.next();
            if (next.isEmpty()) {
                handleAll();
                break;
            }
            onPacket(next.get());
        }
        return Optional.ofNullable(handled.peekFirst());
    }

    public void next() {
        handled.removeFirst();
    }

    public OrderState state() {
        return new OrderState(nanos, places(handled), places(inFlight), cursor.place());
    }

    private void onPacket(RecordedPacket packet) {
        nanos = Math.max(nanos, packet.nanos());
        handleOverdue();
        if (!packet.type().phase().equals(Phase.PLAY)
                || packet.type().equals(Play.Serverbound.CONFIGURATION_ACKNOWLEDGED)) {
            handleAll();
            handle(packet);
        } else if (packet.clientbound()) {
            await(packet);
        } else {
            if (packet.type().equals(Play.Serverbound.PONG)) {
                handleUpTo(PingId.of(packet));
            }
            handle(packet);
        }
    }

    private void handleOverdue() {
        while (!inFlight.isEmpty() && overdue(inFlight.getFirst())) {
            handleFirst();
        }
    }

    private void handleUpTo(PingId ping) {
        if (inFlight.stream().noneMatch(ping::matches)) {
            return;
        }
        RecordedPacket packet;
        do {
            packet = handleFirst();
        } while (!ping.matches(packet));
    }

    private void handleAll() {
        while (!inFlight.isEmpty()) {
            handleFirst();
        }
    }

    private boolean overdue(RecordedPacket first) {
        return nanos - first.nanos() > MAX_WAIT_NANOS || queuedBytes > MAX_WAITING_BYTES;
    }

    private void await(RecordedPacket packet) {
        inFlight.addLast(packet);
        queuedBytes += packet.memory();
    }

    private RecordedPacket handleFirst() {
        RecordedPacket packet = inFlight.removeFirst();
        queuedBytes -= packet.memory();
        handle(packet);
        return packet;
    }

    private void handle(RecordedPacket packet) {
        handled.addLast(packet.at(nanos));
    }

    private static SortedSet<PacketPlace> places(Collection<RecordedPacket> packets) {
        SortedSet<PacketPlace> places = new TreeSet<>();
        packets.forEach(packet -> places.add(packet.place()));
        return places;
    }
}
