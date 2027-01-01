/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless.pipeline;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.headless.HeadlessConnection;
import ac.rook.protocol.headless.HeadlessTime;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.pipeline.Position;

public final class PipelineConnection implements HeadlessConnection {
    private final Connection connection;
    private final PipelineTransport transport;
    private final HeadlessTime time;
    private boolean started;

    public PipelineConnection(Connection connection, PipelineTransport transport, HeadlessTime time) {
        this.connection = connection;
        this.transport = transport;
        this.time = time;
    }

    @Override
    public ProtocolUser user() {
        return connection.user();
    }

    @Override
    public void clientbound(byte[] packet, long nanos) {
        clientbound(Position.SERVER, packet, nanos);
    }

    @Override
    public void serverbound(byte[] packet, long nanos) {
        serverbound(Position.CLIENT, packet, nanos);
    }

    public void clientbound(Position position, byte[] packet, long nanos) {
        read(position, PacketFlow.CLIENTBOUND, packet, nanos);
    }

    public void serverbound(Position position, byte[] packet, long nanos) {
        read(position, PacketFlow.SERVERBOUND, packet, nanos);
    }

    @Override
    public void playerAvailable() {
        connection.playerAvailable();
    }

    @Override
    public void close() {
        connection.close();
    }

    private void read(Position position, PacketFlow flow, byte[] packet, long nanos) {
        start();
        Position at = transport.distinct(position) ? position : Position.DEFAULT;
        time.observe(nanos);
        transport.start(at, flow, packet);
        try {
            connection.reader().read(at, flow, Buffer.wrap(packet), nanos);
        } finally {
            transport.finish();
        }
    }

    private void start() {
        if (started) {
            return;
        }
        started = true;
        connection.start(Position.SERVER);
        if (transport.distinct(Position.CLIENT)) {
            connection.start(Position.CLIENT);
        }
    }
}
