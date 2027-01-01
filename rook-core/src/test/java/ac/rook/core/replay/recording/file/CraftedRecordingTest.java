/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.replay.playback.alert.RecordedAlerts;
import ac.rook.core.replay.playback.seek.Keyframes;
import ac.rook.core.replay.recording.RecordingCursor;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.recording.order.ClientOrder;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// small files that unfold to more than a server has memory for
class CraftedRecordingTest {

    private static final String TOO_LARGE = "The recording needs too much memory for a replay";

    @TempDir
    private Path folder;

    @Test
    void packetsWithoutAPongDoNotAllWait() throws IOException {
        int packets = 300_000;
        CraftedRecording recording = write(file -> {
            for (int index = 0; index < packets; index++) {
                file.packet(Play.Clientbound.SYSTEM_CHAT, 200);
            }
        });

        try (RecordingSource source = recording.open()) {
            ClientOrder order = new ClientOrder(source);
            int read = 0;
            int mostWaiting = 0;
            for (Optional<RecordedPacket> next = order.peek(); next.isPresent(); next = order.peek()) {
                if (read++ % 10_000 == 0) {
                    mostWaiting = Math.max(mostWaiting, order.state().inFlight().size());
                }
                order.next();
            }
            assertThat(read).isEqualTo(packets);
            assertThat(mostWaiting).isBetween(10_000, 1 << 16);
        }
    }

    @Test
    void aWorldOfTooManyEntitiesEndsTheReplay() throws IOException {
        assertTooLarge(write(file -> {
            for (int index = 0; index < 700_000; index++) {
                int id = index;
                file.packet(Play.Clientbound.ADD_ENTITY, add -> {
                    add.entityId(id);
                    add.uuid(new UUID(0, id));
                    add.entityType(EntityType.PIG);
                    add.position(Vector3d.of(id, 64.0, 0.0));
                    add.rotation(new Rotation(0.0F, 0.0F));
                    add.headYaw(0.0F);
                    add.motion(Vector3d.of(0.0, 0.0, 0.0));
                });
            }
        }));
    }

    @Test
    void aWorldOfLongNamesEndsTheReplay() throws IOException {
        String name = "n".repeat(30_000);
        assertTooLarge(write(file -> {
            for (int index = 0; index < 6_000; index++) {
                String team = name + index;
                file.packet(Play.Clientbound.SET_PLAYER_TEAM, set -> {
                    set.name(team);
                    set.action(SetPlayerTeam.Action.ADD);
                    set.parameters(SetPlayerTeam.Parameters.of(Text.literal("")));
                    set.players(List.of());
                });
            }
        }));
    }

    @Test
    void anEndlessConfigurationEndsTheReplay() throws IOException {
        assertTooLarge(write(file -> {
            for (int index = 0; index < 20; index++) {
                file.packet(Configuration.Clientbound.CUSTOM_PAYLOAD, 1 << 20);
            }
        }));
    }

    @Test
    void aSceneOfTooManyBytesIsNotLoaded() throws IOException {
        CraftedRecording recording = write(file -> {
            for (int index = 0; index < 300; index++) {
                file.packet(Play.Clientbound.SYSTEM_CHAT, (1 << 20) + index);
            }
        });

        try (RecordingSource source = recording.open()) {
            SortedSet<PacketPlace> places = new TreeSet<>();
            RecordingCursor cursor = source.open();
            for (Optional<RecordedPacket> next = cursor.next(); next.isPresent(); next = cursor.next()) {
                places.add(next.get().place());
            }
            assertThat(places).hasSize(300);
            assertThatThrownBy(() -> source.packets(places)).hasMessage(TOO_LARGE);
        }
    }

    @Test
    void alertsOfTooManyCharactersAreNotRead() throws IOException {
        String details = "d".repeat(1 << 20);
        CraftedRecording recording = write(file -> {
            for (int index = 0; index < 150; index++) {
                file.flag(details + index);
            }
        });

        try (RecordingSource source = recording.open()) {
            assertThatThrownBy(() -> RecordedAlerts.read(source)).hasMessage(TOO_LARGE);
        }
    }

    private CraftedRecording write(Records records) throws IOException {
        CraftedRecording recording = new CraftedRecording(folder);
        records.writeTo(recording);
        recording.close();
        return recording;
    }

    private static void assertTooLarge(CraftedRecording recording) throws IOException {
        try (RecordingSource source = recording.open()) {
            assertThatThrownBy(() -> Keyframes.read(source, recording.codec())).hasMessage(TOO_LARGE);
        }
    }

    @FunctionalInterface
    private interface Records {

        void writeTo(CraftedRecording file) throws IOException;
    }
}
