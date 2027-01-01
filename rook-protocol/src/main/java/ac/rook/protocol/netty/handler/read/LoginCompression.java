/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.handler.read;

import ac.rook.protocol.connection.Connection;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelPipeline;

// read in ViaVersion and ViaBackwards 5.13.2: from 26.4 on client and server start to compress at another moment than
// before, and between the two the translator compresses packets itself, where vanilla's handlers are not there yet
final class LoginCompression {
    private static final int COMPRESSION_OPTION = 2;

    private final ChannelPipeline pipeline;
    private final Connection connection;
    private boolean started;
    private boolean over;

    LoginCompression(ChannelPipeline pipeline, Connection connection) {
        this.pipeline = pipeline;
        this.connection = connection;
    }

    boolean compressed(PacketFlow flow, int id, ByteBuf packet) {
        if (over) {
            return false;
        }
        Phase reached = connection.phase(Position.CLIENT, PacketFlow.SERVERBOUND);
        over = reached != Phase.HANDSHAKE && reached != Phase.LOGIN;
        if (over) {
            return false;
        }
        if (started) {
            return aheadOfVanilla(flow);
        }
        started = flow == PacketFlow.CLIENTBOUND && starts(id, packet);
        return false;
    }

    private boolean aheadOfVanilla(PacketFlow flow) {
        return switch (flow) {
            case CLIENTBOUND -> pipeline.context("compress") == null;
            case SERVERBOUND -> !confirmsOptions() && pipeline.context("decompress") == null;
        };
    }

    private boolean starts(int id, ByteBuf packet) {
        if (connection.phase(Position.CLIENT, PacketFlow.CLIENTBOUND) != Phase.LOGIN) {
            return false;
        }
        GameData data = connection.user().data();
        return confirmsOptions()
                ? id == data.packetId(Login.Clientbound.APPLY_OPTIONS) && compression(packet)
                : id == data.packetId(Login.Clientbound.SETUP_COMPRESSION);
    }

    // such a client compresses only once it has confirmed them, and by then the server's handlers are there
    private boolean confirmsOptions() {
        return !connection.user().protocol().isBefore(Release.V26_4);
    }

    private static boolean compression(ByteBuf applyOptions) {
        return (applyOptions.getByte(applyOptions.writerIndex() - 1) & COMPRESSION_OPTION) != 0;
    }
}
