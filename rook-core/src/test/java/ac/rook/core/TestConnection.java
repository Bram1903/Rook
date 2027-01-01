/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

// a client of a test on the headless platform, which sends both ways and is taken into play the same way
public interface TestConnection {

    UUID PROFILE = new UUID(1, 2);

    <P extends Packet> byte[] send(PacketType<P> type, Consumer<P> fields);

    <P extends Packet> void sendToClient(PacketType<P> type, Consumer<P> fields);

    default void login(Release release) {
        configure(release);
        join();
    }

    // from the handshake to the end of the configuration, where the server's packets are in play before its login
    // packet
    default void configure(Release release) {
        send(Handshake.Serverbound.INTENTION, intention -> {
            intention.protocolVersion(release.protocol().number());
            intention.serverAddress("localhost");
            intention.serverPort(25565);
            intention.intention(ClientIntent.LOGIN);
        });
        send(Login.Serverbound.HELLO, hello -> {
            hello.name("Player");
            hello.profileId(PROFILE);
        });
        sendToClient(Login.Clientbound.LOGIN_FINISHED, finished -> {
            finished.profile(GameProfile.of(PROFILE, "Player"));
            finished.sessionId(PROFILE);
            finished.options(Set.of());
        });
        send(Login.Serverbound.LOGIN_ACKNOWLEDGED, _ -> {});
        sendToClient(Configuration.Clientbound.FINISH_CONFIGURATION, _ -> {});
        send(Configuration.Serverbound.FINISH_CONFIGURATION, _ -> {});
    }

    // the server's start of a configuration, which the client acknowledges
    default void leavePlay() {
        sendToClient(Play.Clientbound.START_CONFIGURATION, _ -> {});
        send(Play.Serverbound.CONFIGURATION_ACKNOWLEDGED, _ -> {});
    }

    // the login packet of play, which starts a play phase
    default void join() {
        sendToClient(Play.Clientbound.LOGIN, TestConnection::join);
    }

    default void swing(Release release) {
        if (release.protocol().isAtLeast(Release.V26_3)) {
            send(Play.Serverbound.PUNCH, _ -> {});
        } else {
            send(Play.Serverbound.SWING, swing -> swing.hand(InteractionHand.MAIN_HAND));
        }
    }

    static void join(ac.rook.protocol.packet.play.clientbound.player.login.Login login) {
        login.entityId(1);
        login.levels(List.of(Dimension.OVERWORLD));
        login.commonPlayerSpawnInfo(
                CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
    }
}
