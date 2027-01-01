/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.recording;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.headless.HeadlessConnection;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.headless.direct.DirectOutput;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.handshake.Handshake;
import ac.rook.protocol.packet.handshake.Intention;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.login.clientbound.CustomQuery;
import ac.rook.protocol.packet.login.serverbound.CustomQueryAnswer;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

// a recorder that sends while it records a packet nobody listens to, which the next recorder reads as it came
class RecorderSendTest {

    private static final Release RELEASE = Release.V1_21_11;
    private static final int IN_HAND = 1;
    private static final int FROM_ROOK = 2;

    private final HeadlessProtocol headless = HeadlessProtocol.start(Logger.getLogger("RecorderSendTest"));
    private final RookProtocol rook = headless.protocol();
    private final List<String> recorded = new ArrayList<>();
    private final List<String> forwarded = new ArrayList<>();

    // the send waits for the packet in hand, which goes the same way
    @Test
    void behindAPacketToTheClient() {
        connect(Origin.SERVER).clientbound(bytes(query(IN_HAND)), 2);

        assertThat(recorded).containsExactly(line(query(IN_HAND)), line(query(FROM_ROOK)));
        assertThat(forwarded).containsExactly(line(query(IN_HAND)), line(query(FROM_ROOK)));
    }

    // the send goes out at once, inside the recording of the packet in hand
    @Test
    void aheadOfAPacketToTheServer() {
        connect(Origin.CLIENT).serverbound(bytes(queryAnswer()), 2);

        assertThat(recorded).containsExactly(line(query(FROM_ROOK)), line(queryAnswer()));
        assertThat(forwarded).containsExactly(line(query(FROM_ROOK)), line(queryAnswer()));
    }

    private HeadlessConnection connect(Origin inHand) {
        rook.events(Position.DEFAULT).record(user -> packet -> {
            if (packet.origin() == inHand && !packet.type().equals(Handshake.Serverbound.INTENTION)) {
                user.send(query(FROM_ROOK), Position.DEFAULT);
            }
        });
        rook.events(Position.DEFAULT).record(user -> packet -> {
            if (!packet.type().equals(Handshake.Serverbound.INTENTION)) {
                byte[] bytes = new byte[packet.length()];
                packet.copyTo(bytes, 0);
                recorded.add(Arrays.toString(bytes));
            }
        });
        HeadlessConnection connection = headless.connect(RELEASE, new Output());
        connection.serverbound(bytes(intention()), 1);
        forwarded.clear();
        return connection;
    }

    private Packet intention() {
        Intention intention = rook.packet(Handshake.Serverbound.INTENTION);
        intention.protocolVersion(RELEASE.protocol().number());
        intention.serverAddress("localhost");
        intention.serverPort(25565);
        intention.intention(ClientIntent.LOGIN);
        return intention;
    }

    private CustomQuery query(int id) {
        CustomQuery query = rook.packet(Login.Clientbound.CUSTOM_QUERY);
        query.id(id);
        query.payload(PayloadType.bytes(Identifier.withDefaultNamespace("test")), new byte[] {(byte) id});
        return query;
    }

    private CustomQueryAnswer queryAnswer() {
        CustomQueryAnswer answer = rook.packet(Login.Serverbound.CUSTOM_QUERY_ANSWER);
        answer.id(IN_HAND);
        answer.data(new byte[] {1, 2, 3});
        return answer;
    }

    private String line(Packet packet) {
        return Arrays.toString(bytes(packet));
    }

    private byte[] bytes(Packet packet) {
        return rook.codec().encode(HeadlessProtocol.data(RELEASE), packet);
    }

    private final class Output implements DirectOutput {

        @Override
        public void clientbound(byte[] packet) {
            forwarded.add(Arrays.toString(packet));
        }

        @Override
        public void serverbound(byte[] packet) {
            forwarded.add(Arrays.toString(packet));
        }

        @Override
        public void closed(Origin by, @Nullable String reason) {
            throw new AssertionError("Closed by " + by + ": " + reason);
        }
    }
}
