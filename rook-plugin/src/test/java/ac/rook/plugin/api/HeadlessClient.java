/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.headless.HeadlessConnection;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.headless.direct.DirectOutput;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public final class HeadlessClient {

    private final RookProtocol rookProtocol;
    private final HeadlessConnection connection;
    private final LongSupplier clock;
    private final Release release;
    private final List<byte[]> received = new CopyOnWriteArrayList<>();

    public HeadlessClient(HeadlessProtocol platform, RookProtocol rookProtocol, Release release, LongSupplier clock) {
        this.rookProtocol = rookProtocol;
        this.release = release;
        this.connection = platform.connect(release, new Output(received));
        this.clock = clock;
    }

    public ProtocolUser user() {
        return connection.user();
    }

    public void join(UUID uniqueId, String name) {
        send(Handshake.Serverbound.INTENTION, intention -> {
            intention.protocolVersion(release.protocol().number());
            intention.serverAddress("localhost");
            intention.serverPort(25565);
            intention.intention(ClientIntent.LOGIN);
        });
        send(Login.Serverbound.HELLO, hello -> {
            hello.name(name);
            hello.profileId(uniqueId);
        });
        sendToClient(Login.Clientbound.LOGIN_FINISHED, finished -> {
            finished.profile(GameProfile.of(uniqueId, name));
            finished.sessionId(uniqueId);
            finished.options(Set.of());
        });
        send(Login.Serverbound.LOGIN_ACKNOWLEDGED, _ -> {});
        sendToClient(Configuration.Clientbound.FINISH_CONFIGURATION, _ -> {});
        send(Configuration.Serverbound.FINISH_CONFIGURATION, _ -> {});
        sendToClient(Play.Clientbound.LOGIN, login -> {
            login.entityId(1);
            login.levels(List.of(Dimension.OVERWORLD));
            login.commonPlayerSpawnInfo(
                    CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
        });
    }

    <P extends Packet> void send(PacketType<P> type, Consumer<P> fields) {
        connection.serverbound(encode(type, fields), clock.getAsLong());
    }

    public void sendPongs() {
        byte id = encode(Play.Clientbound.PING, _ -> {})[0];
        for (byte[] packet : received) {
            if (packet[0] == id) {
                int ping = rookProtocol
                        .codec()
                        .decode(rookProtocol.codec().data(release), Play.Clientbound.PING, packet)
                        .id();
                send(Play.Serverbound.PONG, pong -> pong.id(ping));
            }
        }
        received.clear();
    }

    public List<byte[]> received() {
        return received;
    }

    void quit() {
        connection.close();
    }

    public <P extends Packet> void sendToClient(PacketType<P> type, Consumer<P> fields) {
        connection.clientbound(encode(type, fields), clock.getAsLong());
    }

    private <P extends Packet> byte[] encode(PacketType<P> type, Consumer<P> fields) {
        P packet = rookProtocol.packet(type);
        fields.accept(packet);
        List<byte[]> bytes = new CopyOnWriteArrayList<>();
        rookProtocol.execute(user(), () -> bytes.add(rookProtocol.codec().encode(user(), packet, Position.DEFAULT)));
        return bytes.getFirst();
    }

    private record Output(List<byte[]> received) implements DirectOutput {

        @Override
        public void clientbound(byte[] packet) {
            received.add(packet);
        }

        @Override
        public void serverbound(byte[] packet) {}

        @Override
        public void closed(Origin by, @Nullable String reason) {}
    }
}
