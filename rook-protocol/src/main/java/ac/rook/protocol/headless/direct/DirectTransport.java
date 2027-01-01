/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless.direct;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.Executor;

public final class DirectTransport implements Transport {
    private final Buffer replacement = new Buffer();
    private final DirectOutput output;
    private final Executor thread;
    private byte[] current = new byte[0];
    private PacketFlow flow = PacketFlow.SERVERBOUND;
    private int reading;
    private boolean flushRequested;

    public DirectTransport(DirectOutput output, Executor thread) {
        this.output = output;
        this.thread = thread;
    }

    void point(byte[] packet, PacketFlow flow) {
        this.current = packet;
        this.flow = flow;
        reading++;
    }

    void finish() {
        reading--;
        if (reading == 0 && flushRequested) {
            flushRequested = false;
            output.flush();
        }
    }

    @Override
    public Buffer replacement() {
        return replacement;
    }

    @Override
    public Object arrived() {
        return current;
    }

    @Override
    public Object forward() {
        return forward(flow, current);
    }

    @Override
    public Object replace(int length) {
        return forward(flow, replacement.copy(0, length));
    }

    @Override
    public void drop() {}

    @Override
    public @Nullable Object send(Position position, CurrentPacket packet) {
        forward(packet.flow(), packet.copyOutgoing());
        return null;
    }

    // what a read hands on goes to the program before the read returns, so a flush requested inside it waits for its
    // end
    @Override
    public void flush() {
        if (reading > 0) {
            flushRequested = true;
        } else {
            output.flush();
        }
    }

    @Override
    public boolean distinct(Position position) {
        return false;
    }

    @Override
    public boolean released(Object message) {
        return true;
    }

    @Override
    public void close(Origin by, @Nullable String reason) {
        output.closed(by, reason);
    }

    @Override
    public Executor thread() {
        return thread;
    }

    private byte[] forward(PacketFlow flow, byte[] packet) {
        switch (flow) {
            case SERVERBOUND -> output.serverbound(packet);
            case CLIENTBOUND -> output.clientbound(packet);
        }
        return packet;
    }
}
