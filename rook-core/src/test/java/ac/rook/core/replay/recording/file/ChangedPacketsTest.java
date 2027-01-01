/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.recording.RecordingCursor;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketCodec;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.SetHealth;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class ChangedPacketsTest {

    @TempDir
    private Path folder;

    @Test
    void aChangedPacketToTheClientIsRecordedAsTheClientGetsIt() throws IOException {
        List<RecordedPacket> packets = replayed(connection -> {
            connection.rook().events(Position.CLIENT).listen(Play.Clientbound.SET_HEALTH, (health, _) -> {
                health.health(5.0F);
            });
            connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(20.0F));
        });

        assertThat(packets(packets, Play.Clientbound.SET_HEALTH))
                .extracting(SetHealth::health)
                .containsExactly(5.0F);
    }

    @Test
    void aChangedPacketToTheServerIsRecordedAsTheClientSentIt() throws IOException {
        List<RecordedPacket> packets = replayed(connection -> {
            connection.rook().events(Position.CLIENT).listen(Play.Serverbound.SET_CARRIED_ITEM, (slot, _) -> {
                slot.slot(5);
            });
            connection.serverbound(Play.Serverbound.SET_CARRIED_ITEM, slot -> slot.slot(3));
        });

        assertThat(packets(packets, Play.Serverbound.SET_CARRIED_ITEM))
                .extracting(SetCarriedItem::slot)
                .containsExactly(3);
    }

    private List<RecordedPacket> replayed(Consumer<RecordedConnection> play) throws IOException {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_3);
        connection.loginIntoPlay(Release.V26_3);
        play.accept(connection);
        connection.close();
        List<RecordedPacket> packets = new ArrayList<>();
        try (RecordingSource source = SavedRecording.open(
                connection.file(),
                new RecordingReader(new Codecs(Optional.empty())),
                connection.rook().codec())) {
            RecordingCursor cursor = source.open();
            for (Optional<RecordedPacket> next = cursor.next(); next.isPresent(); next = cursor.next()) {
                packets.add(next.get());
            }
        }
        return packets;
    }

    private static <P extends Packet> List<P> packets(List<RecordedPacket> packets, PacketType<P> type) {
        PacketCodec codec = HeadlessProtocol.start(Logger.getLogger("ChangedPacketsTest"))
                .protocol()
                .codec();
        return packets.stream()
                .filter(packet -> packet.type().equals(type))
                .map(packet -> codec.decode(HeadlessProtocol.data(Release.V26_3), type, packet.bytes()))
                .toList();
    }
}
