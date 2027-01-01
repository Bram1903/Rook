/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.hold;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.event.packet.Hold;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;

final class HoldQueue implements Hold {
    // both far more than a client sends in the one tick a hold lasts: Paper kicks at 3,500 packets in 7 seconds, and
    // vanilla reads no packet larger than 8 MiB
    private static final int MAX_PACKETS = 4_096;
    private static final int MAX_BYTES = 16 << 20;

    private final ConnectionHolds holds;
    private final ReadPosition at;
    private final PacketFlow flow;
    private final WaitingPackets packets;
    private final CurrentPacket released;
    private final Runnable releaseTask = this::releaseNow;
    private final Runnable sendTask = this::sendReleased;
    private volatile boolean active;
    private boolean sending;
    private int arrived;

    HoldQueue(ConnectionHolds holds, ReadPosition at, PacketFlow flow) {
        this.holds = holds;
        this.at = at;
        this.flow = flow;
        this.packets = new WaitingPackets(flow);
        this.released = new CurrentPacket(new Buffer());
    }

    void hold() {
        if (!active) {
            arrived = 0;
        }
        active = true;
    }

    boolean waiting() {
        return active || packets.waiting();
    }

    // what waits for the client is as much as netty would keep for it, so only what the client sends has a limit
    boolean full(CurrentPacket packet) {
        arrived++;
        return flow == PacketFlow.SERVERBOUND
                && (arrived > MAX_PACKETS || packets.bytes() + packet.outgoingLength() > MAX_BYTES);
    }

    void add(CurrentPacket packet) {
        packets.add(packet);
    }

    void drain(boolean disconnect) {
        if (disconnect || at.phases().phase(flow) != Phase.PLAY) {
            active = false;
        }
        if (!active) {
            packets.releaseAll();
            sendReleased();
        }
    }

    @Override
    public boolean active() {
        return active;
    }

    @Override
    public void release() {
        if (holds.thread().onThread()) {
            releaseNow();
        } else {
            holds.thread().submit(releaseTask);
        }
    }

    // what was released goes on once the packet in hand leaves its position, never inside a listener
    private void releaseNow() {
        if (!active) {
            return;
        }
        active = false;
        packets.releaseAll();
        if (holds.handling()) {
            holds.thread().execute(sendTask);
        } else {
            sendReleased();
        }
    }

    @Override
    public boolean cancel(long serial) {
        if (!holds.thread().onThread()) {
            throw new IllegalStateException("Dropped a stored packet on the thread "
                    + Thread.currentThread().getName() + ", use user.execute");
        }
        return packets.cancel(serial);
    }

    void end() {
        active = false;
        packets.clear();
    }

    // a packet that arrives while released ones go on is added behind them and goes on in the same loop
    private void sendReleased() {
        if (sending) {
            return;
        }
        sending = true;
        try {
            while (packets.hasReleased()) {
                if (packets.next(released)) {
                    holds.send(at.position(), released);
                }
            }
        } finally {
            sending = false;
            packets.compact();
        }
    }
}
