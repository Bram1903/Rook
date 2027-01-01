/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless.pipeline;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Transport;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Executor;

public final class PipelineTransport implements Transport {
    private static final int NO_TRANSLATOR = -1;

    private final Buffer replacement = new Buffer();
    private final Deque<PassingPacket> passing = new ArrayDeque<>();
    private final PipelineOutput output;
    private final Executor thread;
    private final @Nullable Protocol client;
    private byte @Nullable [] given;

    public PipelineTransport(PipelineOutput output, Executor thread, @Nullable Protocol client) {
        this.output = output;
        this.thread = thread;
        this.client = client;
    }

    // a packet that reaches a position while another is read there goes on behind that one
    @SuppressWarnings("ReferenceEquality")
    void start(Position position, PacketFlow flow, byte[] packet) {
        if (packet == given) {
            given = null;
        }
        PassingPacket outer = at(position, flow);
        List<byte[]> forwarded = outer == null ? new ArrayList<>() : outer.forwarded();
        passing.push(new PassingPacket(position, flow, packet, forwarded));
    }

    void finish() {
        PassingPacket read = passing.pop();
        if (at(read.position(), read.flow()) != null) {
            return;
        }
        for (byte[] packet : read.forwarded()) {
            give(read.position(), read.flow(), packet);
        }
    }

    @Override
    public Buffer replacement() {
        return replacement;
    }

    @Override
    public Object arrived() {
        return passing.element().packet();
    }

    @Override
    public Object forward() {
        PassingPacket read = passing.element();
        read.forwarded().add(read.packet());
        return read.packet();
    }

    @Override
    public Object replace(int length) {
        byte[] replaced = replacement.copy(0, length);
        passing.element().forwarded().add(replaced);
        return replaced;
    }

    @Override
    public void drop() {}

    @Override
    public @Nullable Object send(Position position, CurrentPacket packet) {
        byte[] sent = packet.copyOutgoing();
        PassingPacket there = at(position, packet.flow());
        if (there != null) {
            there.forwarded().add(sent);
            return sent;
        }
        byte[] outer = given;
        given = sent;
        give(position, packet.flow(), sent);
        boolean stillGiven = given != null;
        given = outer;
        return stillGiven ? sent : null;
    }

    @Override
    public void flush() {}

    @Override
    public boolean distinct(Position position) {
        return switch (position) {
            case DEFAULT -> false;
            case SERVER -> true;
            case CLIENT -> client != null;
        };
    }

    @Override
    public boolean released(Object message) {
        return false;
    }

    @Override
    public void close(Origin by, @Nullable String reason) {
        output.closed(by, reason);
    }

    @Override
    public Executor thread() {
        return thread;
    }

    @Override
    public int clientProtocol() {
        return client == null ? NO_TRANSLATOR : client.number();
    }

    private void give(Position position, PacketFlow flow, byte[] packet) {
        switch (flow) {
            case SERVERBOUND -> output.serverbound(position, packet);
            case CLIENTBOUND -> output.clientbound(position, packet);
        }
    }

    private @Nullable PassingPacket at(Position position, PacketFlow flow) {
        for (PassingPacket packet : passing) {
            if (packet.at(position, flow)) {
                return packet;
            }
        }
        return null;
    }
}
