/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.headless.direct;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.headless.HeadlessConnection;
import ac.rook.protocol.headless.HeadlessTime;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.pipeline.Position;

public final class DirectConnection implements HeadlessConnection {
    private final Connection connection;
    private final DirectTransport transport;
    private final HeadlessTime time;

    public DirectConnection(Connection connection, DirectTransport transport, HeadlessTime time) {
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
        read(PacketFlow.CLIENTBOUND, packet, nanos);
    }

    // one more packet a translator made of the last, which has the serial of that one
    public void translated(byte[] packet, long nanos) {
        connection.serials(PacketFlow.CLIENTBOUND).repeatLast();
        clientbound(packet, nanos);
    }

    @Override
    public void serverbound(byte[] packet, long nanos) {
        read(PacketFlow.SERVERBOUND, packet, nanos);
    }

    @Override
    public void playerAvailable() {
        connection.playerAvailable();
    }

    @Override
    public void close() {
        connection.close();
    }

    private void read(PacketFlow flow, byte[] packet, long nanos) {
        transport.point(packet, flow);
        try {
            time.observe(nanos);
            connection.reader().read(Position.DEFAULT, flow, Buffer.wrap(packet), nanos);
        } finally {
            transport.finish();
        }
    }
}
