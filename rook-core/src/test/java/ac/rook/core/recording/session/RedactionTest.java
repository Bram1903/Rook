/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.signature.LastSeenMessages;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.login.Login;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class RedactionTest {

    private static final String ADDRESS = "203.0.113.9";
    private static final String SECRET = "shared-secret-42";
    private static final int QUERY = 7;

    @TempDir
    Path folder;

    @Test
    void writesOnlyTheHostOfAHandshake() throws Exception {
        String properties = "[{\"name\":\"bungeeguard-token\",\"value\":\"" + SECRET + "\"}]";
        assertThat(handshake("localhost\0" + ADDRESS + "\0" + "00000000000000010000000000000002\0" + properties))
                .contains("localhost")
                .doesNotContain(ADDRESS, SECRET);
    }

    @Test
    void writesOnlyTheHostOfAHandshakeBehindTcpShield() throws Exception {
        assertThat(handshake("localhost///" + ADDRESS + ":50000///1700000000///" + SECRET))
                .contains("localhost")
                .doesNotContain(ADDRESS, SECRET);
    }

    @Test
    void writesNothingOfAVelocityResponse() throws Exception {
        assertThat(text(responseOf(velocity(response(ADDRESS))))).doesNotContain(ADDRESS, "Player");
    }

    @Test
    void writesOnlyTheNameOfACommand() throws Exception {
        assertThat(commands("login " + SECRET, "authme:register " + SECRET + " " + SECRET, "msg Player " + SECRET))
                .contains("login", "authme:register", "msg")
                .doesNotContain(SECRET, "Player");
    }

    @Test
    void leavesThePacketsOfTheChatOut() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.handshake(Release.V26_4, "localhost", ClientIntent.LOGIN);
        connection.hello();
        connection.intoPlay();
        connection.serverbound(Play.Serverbound.CHAT, chat -> {
            chat.message(SECRET);
            chat.timeStamp(Instant.EPOCH);
            chat.lastSeenMessages(LastSeenMessages.EMPTY);
        });
        connection.clientbound(Play.Clientbound.SYSTEM_CHAT, chat -> chat.content(Text.literal(SECRET)));
        List<FileRecord.Packet> packets = RecordingSessionTest.packets(connection.close());
        assertThat(packets.stream().map(RedactionTest::text)).noneMatch(text -> text.contains(SECRET));
        assertThat(packets.stream().filter(FileRecord.Packet::redacted)).hasSize(2);
    }

    @Test
    void writesOnlyTheChannelOfAPluginMessageRookDoesNotRead() throws Exception {
        assertThat(payloads("voicechat:secret", "bungeecord:main"))
                .contains("voicechat:secret", "bungeecord:main")
                .doesNotContain(SECRET);
    }

    @Test
    void writesThePluginMessagesModsAreFoundBy() throws Exception {
        assertThat(payloads("minecraft:register", "lunar:apollo", "marlowcrystal:version"))
                .containsSubsequence(SECRET, SECRET, SECRET, SECRET, SECRET, SECRET);
    }

    // each from the client and from the server
    private String payloads(String... channels) throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        for (String channel : channels) {
            byte[] secret = SECRET.getBytes(StandardCharsets.UTF_8);
            connection.serverbound(Play.Serverbound.CUSTOM_PAYLOAD, payload -> payload.payload(channel, secret));
            PayloadType<byte[]> type = PayloadType.bytes(Identifier.parse(channel));
            connection.clientbound(Play.Clientbound.CUSTOM_PAYLOAD, payload -> payload.payload(type, secret));
        }
        return RecordingSessionTest.packets(connection.close()).stream()
                .map(RedactionTest::text)
                .collect(Collectors.joining());
    }

    private String commands(String... commands) throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.handshake(Release.V26_4, "localhost", ClientIntent.LOGIN);
        connection.hello();
        connection.intoPlay();
        for (String command : commands) {
            connection.serverbound(Play.Serverbound.CHAT_COMMAND, packet -> packet.command(command));
        }
        return RecordingSessionTest.packets(connection.close()).stream()
                .filter(packet -> packet.phase().equals("play") && !packet.clientbound())
                .map(RedactionTest::text)
                .collect(Collectors.joining());
    }

    private String handshake(String host) throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.handshake(Release.V26_4, host, ClientIntent.LOGIN);
        connection.hello();
        connection.intoPlay();
        return text(RecordingSessionTest.packets(connection.close()).getFirst());
    }

    private List<FileRecord.Packet> velocity(byte[] response) throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.handshake(Release.V26_4, "localhost", ClientIntent.LOGIN);
        connection.hello();
        connection.clientbound(Login.Clientbound.CUSTOM_QUERY, query -> {
            query.id(QUERY);
            query.payload(PayloadType.bytes(new Identifier("velocity", "player_info")), new byte[] {4});
        });
        connection.serverbound(Login.Serverbound.CUSTOM_QUERY_ANSWER, reply -> {
            reply.id(QUERY);
            reply.data(response);
        });
        connection.intoPlay();
        return RecordingSessionTest.packets(connection.close());
    }

    private static FileRecord.Packet responseOf(List<FileRecord.Packet> packets) {
        return packets.stream()
                .filter(packet -> packet.phase().equals("login") && !packet.clientbound())
                .toList()
                .get(1);
    }

    // a signature, the forwarding version, the address, the unique id, the name and no properties
    private static byte[] response(String address) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(new byte[32]);
        out.write(4);
        string(out, address);
        out.writeBytes(new byte[16]);
        string(out, "Player");
        out.write(0);
        return out.toByteArray();
    }

    private static void string(ByteArrayOutputStream out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        out.write(bytes.length);
        out.writeBytes(bytes);
    }

    private static String text(FileRecord.Packet packet) {
        return new String(packet.bytes(), StandardCharsets.ISO_8859_1);
    }
}
