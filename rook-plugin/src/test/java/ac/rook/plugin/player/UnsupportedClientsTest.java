/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.section.MemorySection;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.headless.pipeline.PipelineConnection;
import ac.rook.protocol.headless.pipeline.PipelineOutput;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class UnsupportedClientsTest {

    private static final UUID PLAYER = new UUID(1, 2);
    private static final Release SERVER = Release.V1_21_11;
    private static final Protocol BEFORE_1_21_4 = Protocol.of(768);

    private final HeadlessProtocol platform =
            HeadlessProtocol.start(Logger.getLogger(UnsupportedClientsTest.class.getName()));
    private final RookProtocol rookProtocol = platform.protocol();
    private final Output output = new Output();

    @Test
    void kicksAnOlderClientAtItsLogin() {
        login(BEFORE_1_21_4, Map.of());

        assertThat(output.closed).hasSize(1);
    }

    @Test
    void letsTheOldestSupportedClientJoin() {
        login(Release.V1_21_4.protocol(), Map.of());

        assertThat(output.closed).isEmpty();
    }

    @Test
    void letsAnOlderClientJoinWhereTheConfigAllowsIt() {
        login(BEFORE_1_21_4, Map.of("connection.allow-unsupported-clients", "true"));

        assertThat(output.closed).isEmpty();
    }

    // through a translator, on a server Rook runs on
    private void login(Protocol client, Map<String, String> settings) {
        MemorySection none = new MemorySection(Map.of());
        RookConfig config = RookConfig.read(new MemorySection(settings), none, none, none, CheckRegistry.standard());
        UnsupportedClients.register(rookProtocol, new ConfigHolder(config), SERVER.toString());
        PipelineConnection connection = platform.connect(SERVER, client, output);
        connection.serverbound(
                Position.DEFAULT,
                encode(connection, Handshake.Serverbound.INTENTION, intention -> {
                    intention.protocolVersion(client.number());
                    intention.serverAddress("localhost");
                    intention.serverPort(25565);
                    intention.intention(ClientIntent.LOGIN);
                }),
                0);
        connection.serverbound(
                Position.DEFAULT,
                encode(connection, Login.Serverbound.HELLO, hello -> {
                    hello.name("Steve");
                    hello.profileId(PLAYER);
                }),
                0);
        connection.clientbound(
                Position.DEFAULT,
                encode(connection, Login.Clientbound.LOGIN_FINISHED, finished -> {
                    finished.profile(GameProfile.of(PLAYER, "Steve"));
                    finished.sessionId(PLAYER);
                    finished.options(Set.of());
                }),
                0);
    }

    private <P extends Packet> byte[] encode(PipelineConnection connection, PacketType<P> type, Consumer<P> fields) {
        P packet = rookProtocol.packet(type);
        fields.accept(packet);
        List<byte[]> bytes = new ArrayList<>();
        rookProtocol.execute(
                connection.user(),
                () -> bytes.add(rookProtocol.codec().encode(connection.user(), packet, Position.DEFAULT)));
        return bytes.getFirst();
    }

    private static final class Output implements PipelineOutput {

        private final List<String> closed = new ArrayList<>();

        @Override
        public void clientbound(Position position, byte[] packet) {}

        @Override
        public void serverbound(Position position, byte[] packet) {}

        @Override
        public void closed(Origin by, @Nullable String reason) {
            closed.add(String.valueOf(reason));
        }
    }
}
