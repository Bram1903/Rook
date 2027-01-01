/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.TestConnection;
import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.protocol.network.connection.ClientIntent;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.status.Status;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class RecordingSessionTest {

    private static final Protocol BEFORE_1_21_4 = Protocol.of(768);

    @TempDir
    Path folder;

    @Test
    void recordsAPlayerFromItsFirstPacketToItsCloseWithTheHeaderFirst() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.advanceTo(10_000);
        connection.onPlayer(player -> player.serverTicks().serverTickStart(10_000));
        connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(20.0F));
        connection.onPlayer(player -> player.serverTicks().serverTickEnd(10_500));
        connection.serverbound(Play.Serverbound.PONG, pong -> pong.id(-65_536));
        List<FileRecord> records = connection.close();

        FileRecord.Header header = (FileRecord.Header) records.getFirst();
        assertThat(header.nanos()).isEqualTo(RecordedConnection.OPENED);
        assertThat(header.entries())
                .containsEntry("player.name", "Player")
                .containsEntry("player.uuid", TestConnection.PROFILE.toString())
                .containsEntry(
                        "player.protocol",
                        Integer.toString(Release.V26_4.protocol().number()))
                .containsKeys("rook.version", "rook.commit");
        List<FileRecord.Packet> packets = packets(records);
        assertThat(packets.getFirst().phase()).isEqualTo("handshake");
        assertThat(packets.getFirst().origin()).isEqualTo("client");
        assertThat(records)
                .filteredOn(record ->
                        record instanceof FileRecord.Note note && note.entries().containsKey("inbound"))
                .hasSize(1);
        assertThat(records).filteredOn(FileRecord.ServerTick.class::isInstance).hasSize(2);
        assertThat(packets)
                .filteredOn(FileRecord.Packet::own)
                .hasSize(2)
                .allMatch(FileRecord.Packet::clientbound)
                .allMatch(packet -> packet.origin().equals("Rook"));
        assertThat(packets)
                .filteredOn(packet -> !packet.clientbound() && packet.cancelled())
                .hasSize(1);
        assertThat(records.getLast()).isInstanceOf(FileRecord.End.class);
        assertThat(((FileRecord.End) records.getLast()).reason()).isEqualTo("closed by client");
    }

    @Test
    void writesWhatAListenerChangedAndCancelled() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.rook().events(Position.CLIENT).listen(Play.Clientbound.SET_HEALTH, (health, context) -> {
            health.food(3);
            if (health.health() == 1.0F) {
                context.cancel();
            }
        });
        connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(20.0F));
        connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(1.0F));
        List<FileRecord> records = connection.close();

        assertThat(packets(records))
                .filteredOn(FileRecord.Packet::changed)
                .singleElement()
                .satisfies(changed -> assertThat(changed.origin()).isEqualTo("Rook"));
        assertThat(packets(records))
                .filteredOn(FileRecord.Packet::cancelled)
                .singleElement()
                .satisfies(cancelled -> assertThat(cancelled.origin()).isEqualTo("server"));
    }

    @Test
    void writesADecisionBehindThePacketThatCausedIt() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        connection.loginIntoPlay(Release.V26_4);
        connection.flag(7_000);
        List<FileRecord> records = connection.close();

        assertThat(records)
                .filteredOn(FileRecord.Event.class::isInstance)
                .containsExactly(new FileRecord.Event(7_000, "flag", EventFields.of(RecordedConnection.FLAG, "test")));
    }

    @Test
    void leavesNoFileForAStatusPingOrAClientThatGetsNoPlayer() throws Exception {
        RecordedConnection ping = new RecordedConnection(folder.resolve("ping"), Release.V26_4);
        ping.handshake(Release.V26_4, "localhost", ClientIntent.STATUS);
        ping.serverbound(Status.Serverbound.STATUS_REQUEST, _ -> {});
        assertThat(ping.close()).isEmpty();

        RecordedConnection old = new RecordedConnection(folder.resolve("old"), Release.V1_21_11, BEFORE_1_21_4);
        old.loginIntoPlay(BEFORE_1_21_4);
        assertThat(old.player()).isNull();
        assertThat(old.close()).isEmpty();

        assertThat(Files.exists(ping.file())).isFalse();
        assertThat(Files.exists(old.file())).isFalse();
    }

    public static List<FileRecord.Packet> packets(List<FileRecord> records) {
        return records.stream()
                .filter(FileRecord.Packet.class::isInstance)
                .map(FileRecord.Packet.class::cast)
                .toList();
    }
}
