/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.viaversion;

import ac.rook.core.replay.scene.translation.PacketTranslator;
import ac.rook.protocol.packet.type.Phase;
import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.connection.ProtocolInfo;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.protocol.ProtocolManager;
import com.viaversion.viaversion.api.protocol.ProtocolPathEntry;
import com.viaversion.viaversion.api.protocol.packet.State;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.connection.UserConnectionImpl;
import com.viaversion.viaversion.exception.CancelEncoderException;
import com.viaversion.viaversion.protocol.ProtocolPipelineImpl;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// a connection of ViaVersion without a player, for what its client would get. Only this class uses the two classes that
// are not in the API of ViaVersion
final class ViaVersionTranslator implements PacketTranslator {

    private final EmbeddedChannel channel = new EmbeddedChannel();
    private final UserConnection connection = new UserConnectionImpl(channel, false);

    private ViaVersionTranslator(ProtocolVersion recorded, ProtocolVersion viewer, List<ProtocolPathEntry> path) {
        // ViaVersion writes the packets it adds after the handler with this name, and drops them where there is none
        String encoder = Via.getManager().getInjector().getEncoderName();
        ProtocolInfo info = connection.getProtocolInfo();

        channel.pipeline().addLast(encoder, new ChannelOutboundHandlerAdapter());
        new ProtocolPipelineImpl(connection);
        info.setServerProtocolVersion(recorded);
        info.setProtocolVersion(viewer);
        info.setUuid(UUID.randomUUID());
        info.setUsername("Replay");
        path.forEach(step -> info.getPipeline().add(step.protocol()));
    }

    static Optional<PacketTranslator> between(int recorded, int viewer) {
        ProtocolManager protocols = Via.getManager().getProtocolManager();
        ProtocolVersion server = ProtocolVersion.getProtocol(recorded);
        ProtocolVersion client = ProtocolVersion.getProtocol(viewer);
        List<ProtocolPathEntry> path = protocols.getProtocolPath(client, server);
        if (path == null) {
            return Optional.empty();
        }
        path.forEach(
                step -> protocols.completeMappingDataLoading(step.protocol().getClass()));
        return Optional.of(new ViaVersionTranslator(server, client, path));
    }

    @Override
    public List<byte[]> translate(Phase phase, byte[] packet) throws IOException {
        State state = phase.equals(Phase.CONFIGURATION) ? State.CONFIGURATION : State.PLAY;
        connection.getProtocolInfo().setServerState(state);
        connection.getProtocolInfo().setClientState(state);
        List<byte[]> translated = new ArrayList<>(1);
        ByteBuf buffer = Unpooled.buffer(packet.length).writeBytes(packet);
        try {
            connection.transformClientbound(buffer, CancelEncoderException::generate);
            takeAdded(translated);
            translated.add(ByteBufUtil.getBytes(buffer));
        } catch (CancelEncoderException cancelled) {
            takeAdded(translated);
        } catch (Exception | LinkageError failure) {
            throw new IOException("Failed to translate a packet: " + failure, failure);
        } finally {
            buffer.release();
        }
        // the packets it adds after this one
        channel.runPendingTasks();
        takeAdded(translated);
        return translated;
    }

    private void takeAdded(List<byte[]> translated) {
        for (ByteBuf added = channel.readOutbound(); added != null; added = channel.readOutbound()) {
            translated.add(ByteBufUtil.getBytes(added));
            added.release();
        }
    }
}
