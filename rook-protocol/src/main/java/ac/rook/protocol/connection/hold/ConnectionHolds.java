/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.hold;

import ac.rook.protocol.connection.ConnectionCloser;
import ac.rook.protocol.connection.ConnectionEnd;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.PacketStack;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.connection.serial.ConnectionSerials;
import ac.rook.protocol.connection.thread.UserThread;
import ac.rook.protocol.event.packet.Hold;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ConnectionHolds {
    private static final @Nullable HoldQueue[] NONE = new HoldQueue[0];
    private static final int FLOWS = PacketFlow.values().length;

    private final ConnectionSerials serials;
    private final PacketStack stack;
    private final UserThread thread;
    private final ConnectionEnd ending;
    private final ConnectionCloser closer;
    private @Nullable HoldQueue[] queues = NONE;

    public ConnectionHolds(
            ConnectionSerials serials,
            PacketStack stack,
            UserThread thread,
            ConnectionEnd ending,
            ConnectionCloser closer) {
        this.serials = serials;
        this.stack = stack;
        this.thread = thread;
        this.ending = ending;
        this.closer = closer;
    }

    public boolean holding(Position position, PacketFlow flow) {
        HoldQueue queue = queues == NONE ? null : queues[index(position, flow)];
        return queue != null && queue.waiting();
    }

    public void add(Position position, CurrentPacket packet) {
        HoldQueue queue = Objects.requireNonNull(queues[index(position, packet.flow())]);
        if (queue.full(packet)) {
            closer.closeHostile("too many packets in one tick");
            return;
        }
        boolean disconnect = Play.Clientbound.DISCONNECT.equals(packet.type());
        if (!packet.cancelled()) {
            queue.add(packet);
        }
        queue.drain(disconnect);
    }

    public Hold hold(ReadPosition at, PacketFlow flow) {
        if (queues == NONE) {
            queues = new HoldQueue[Position.values().length * FLOWS];
        }
        int index = index(at.position(), flow);
        HoldQueue queue = queues[index];
        if (queue == null) {
            queue = new HoldQueue(this, at, flow);
            queues[index] = queue;
        }
        queue.hold();
        return queue;
    }

    void send(Position position, CurrentPacket packet) {
        if (!ending.stopped()) {
            serials.of(packet.flow()).send(position, packet);
        }
    }

    UserThread thread() {
        return thread;
    }

    boolean handling() {
        return !stack.empty();
    }

    public void releaseAll() {
        for (HoldQueue queue : queues) {
            if (queue != null) {
                queue.release();
            }
        }
    }

    public void end() {
        for (HoldQueue queue : queues) {
            if (queue != null) {
                queue.end();
            }
        }
    }

    private static int index(Position position, PacketFlow flow) {
        return position.ordinal() * FLOWS + flow.ordinal();
    }
}
