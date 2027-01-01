/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.viewer.control.Control;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.headless.direct.DirectOutput;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ReplayViewerTest {

    private static final int RETURN = 7;
    private static final Vector3d STANDING = Vector3d.of(0.5, 64.0, 0.5);

    private final List<PacketType<?>> toClient = new ArrayList<>();
    private final List<PacketType<?>> toServer = new ArrayList<>();
    private final List<String> server = new ArrayList<>();
    private final CountedOutput output = new CountedOutput();

    @TempDir
    private Path folder;

    private @Nullable ShownReplay shown;

    static Stream<Release> releases() {
        return Stream.of(Release.V1_21_4, Release.V1_21_11, Release.V26_3, Release.V26_4);
    }

    @ParameterizedTest
    @MethodSource("releases")
    void goesInAndComesBack(Release release) {
        RecordedConnection connection = connect(release);
        ReplayViewer viewer = enter(connection);

        assertThat(toClient)
                .containsExactly(
                        Play.Clientbound.RESPAWN,
                        Play.Clientbound.TICKING_STATE,
                        Play.Clientbound.PLAYER_ABILITIES,
                        Play.Clientbound.PLAYER_POSITION,
                        Play.Clientbound.UPDATE_MOB_EFFECT,
                        Play.Clientbound.GAME_EVENT,
                        Play.Clientbound.CHUNK_BATCH_START,
                        Play.Clientbound.PLAYER_INFO_UPDATE,
                        Play.Clientbound.ADD_ENTITY,
                        Play.Clientbound.SET_EQUIPMENT,
                        Play.Clientbound.ENTITY_POSITION_SYNC,
                        Play.Clientbound.ROTATE_HEAD,
                        Play.Clientbound.CHUNK_BATCH_FINISHED,
                        Play.Clientbound.CONTAINER_SET_CONTENT,
                        Play.Clientbound.SET_HELD_SLOT);
        assertThat(server).containsExactly("entered");
        assertThat(exempt(connection)).isTrue();
        connection.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept(accept, -1));
        assertThat(player(connection).teleports().pending()).isFalse();

        sendFromBothSides(connection);
        assertThat(toClient).containsExactly(Play.Clientbound.SYSTEM_CHAT);
        assertThat(toServer).containsExactly(Play.Serverbound.CLIENT_TICK_END, Play.Serverbound.CHAT_COMMAND);

        viewer.leave();
        assertThat(server).containsExactly("entered", "send world");
        sendFromBothSides(connection);
        assertThat(toClient).containsExactly(Play.Clientbound.SYSTEM_CHAT);

        sendWorld(connection);
        sendFromBothSides(connection);
        assertThat(toClient).containsExactly(Play.Clientbound.SET_HEALTH, Play.Clientbound.SYSTEM_CHAT);
        assertThat(toServer).containsExactly(Play.Serverbound.CLIENT_TICK_END, Play.Serverbound.CHAT_COMMAND);

        clear();
        connection.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept(accept, RETURN));
        connection.serverbound(Play.Serverbound.SET_CARRIED_ITEM, _ -> {});
        assertThat(toServer).containsExactly(Play.Serverbound.ACCEPT_TELEPORTATION, Play.Serverbound.SET_CARRIED_ITEM);
        assertThat(exempt(connection)).isTrue();
        connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        assertThat(exempt(connection)).isFalse();
        assertThat(server).containsExactly("entered", "send world", "ended");
    }

    @Test
    void endsAtThePongOfAClientThatNeverAccepts() {
        RecordedConnection connection = connect(Release.V26_3);
        enter(connection).leave();
        sendWorld(connection);

        connection.clientbound(Play.Clientbound.PING, ping -> ping.id(3));
        assertThat(exempt(connection)).isTrue();
        connection.serverbound(Play.Serverbound.PONG, pong -> pong.id(3));

        assertThat(exempt(connection)).isFalse();
        assertThat(server).containsExactly("entered", "send world", "ended");
    }

    @Test
    void entersOnlyOutsideABundle() {
        RecordedConnection connection = connect(Release.V26_3);
        connection.clientbound(Play.Clientbound.BUNDLE_DELIMITER, _ -> {});
        enter(connection);
        assertThat(exempt(connection)).isFalse();

        connection.clientbound(Play.Clientbound.BUNDLE_DELIMITER, _ -> {});
        connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        assertThat(exempt(connection)).isTrue();
    }

    @Test
    void whatWaitsInAHoldReachesTheServer() {
        RecordedConnection connection = connect(Release.V26_3);
        start(connection);
        int before = output.packets;

        connection.serverbound(Play.Serverbound.PUNCH, _ -> {});
        assertThat(output.packets).isEqualTo(before);
        connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});

        assertThat(exempt(connection)).isTrue();
        assertThat(output.packets).isEqualTo(before + 2);
    }

    @Test
    void aClientThatEndsNoTickNeverEnters() {
        RecordedConnection connection = connect(Release.V26_3);
        start(connection).stopEntering();
        connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});

        assertThat(server).containsExactly("not entered", "ended");
        assertThat(exempt(connection)).isFalse();
    }

    @Test
    void whoDisconnectedJustBeforeLeavesNothingBehind() {
        RecordedConnection connection = connect(Release.V26_3);
        player(connection).disconnected(true);
        shown = TestReplay.open(folder, connection, ReplayViewerTest::standStill);
        ReplayViewers viewers = new ReplayViewers(connection.rook());

        viewers.enter(player(connection), TestReplay.request(shown, new ServerLog(server)));

        assertThat(server).containsExactly("ended");
        assertThat(viewers.of(player(connection).user())).isEmpty();
    }

    @Test
    void aTeleportOfTheServerEndsTheReplay() {
        RecordedConnection connection = connect(Release.V26_3);
        enter(connection);
        clear();

        connection.clientbound(Play.Clientbound.PLAYER_POSITION, ReplayViewerTest::teleport);

        assertThat(toClient).doesNotContain(Play.Clientbound.PLAYER_POSITION);
        assertThat(server).containsExactly("entered", "send world");
    }

    @Test
    void aButtonThatStaysDownUsesAControlOnce() throws IOException {
        RecordedConnection connection = connect(Release.V26_3);
        enter(connection);
        connection.serverbound(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {});
        connection.serverbound(Play.Serverbound.SET_CARRIED_ITEM, slot -> slot.slot(Control.PAUSE.slot()));
        for (int tick = 0; tick < 16; tick++) {
            if (tick % 4 == 0) {
                connection.serverbound(Play.Serverbound.USE_ITEM, ReplayViewerTest::use);
            }
            connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        }

        shown.replay().advance(1);

        assertThat(shown.replay().status().paused()).isTrue();
    }

    @Test
    void theLeaveControlTakesTheViewerBack() {
        RecordedConnection connection = connect(Release.V26_3);
        enter(connection);
        connection.serverbound(Play.Serverbound.SET_CARRIED_ITEM, slot -> slot.slot(Control.LEAVE.slot()));
        connection.serverbound(Play.Serverbound.USE_ITEM, ReplayViewerTest::use);

        assertThat(server).containsExactly("entered", "send world");
    }

    private RecordedConnection connect(Release release) {
        RecordedConnection connection = new RecordedConnection(folder, release, output);
        connection.loginIntoPlay(release);
        connection.rook().events(Position.CLIENT).after(PacketTypes.of(Play.Clientbound.types()), (packet, context) -> {
            if (!context.cancelled()) {
                toClient.add(packet.type());
            }
        });
        connection.rook().events(Position.SERVER).after(PacketTypes.of(Play.Serverbound.types()), (packet, context) -> {
            if (!context.cancelled()) {
                toServer.add(packet.type());
            }
        });
        return connection;
    }

    private ReplayViewer enter(RecordedConnection connection) {
        ReplayViewer viewer = start(connection);
        connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        return viewer;
    }

    private ReplayViewer start(RecordedConnection connection) {
        shown = TestReplay.open(folder, connection, ReplayViewerTest::standStill);
        return new ReplayViewers(connection.rook())
                .enter(player(connection), TestReplay.request(shown, new ServerLog(server)));
    }

    private static void standStill(RecordedConnection recorded) {
        recorded.clientbound(Play.Clientbound.PLAYER_POSITION, ReplayViewerTest::teleport);
    }

    private void sendFromBothSides(RecordedConnection connection) {
        clear();
        connection.clientbound(Play.Clientbound.SET_HEALTH, health -> health.health(20.0F));
        connection.clientbound(Play.Clientbound.SYSTEM_CHAT, chat -> chat.content(Text.literal("hello")));
        connection.serverbound(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, _ -> {});
        connection.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        connection.serverbound(Play.Serverbound.CHAT_COMMAND, command -> command.command("list"));
    }

    private static void sendWorld(RecordedConnection connection) {
        connection.clientbound(Play.Clientbound.RESPAWN, respawn -> {
            respawn.commonPlayerSpawnInfo(
                    CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
            respawn.dataToKeep(Set.of());
        });
        connection.clientbound(Play.Clientbound.PLAYER_POSITION, ReplayViewerTest::teleport);
    }

    private static void use(UseItem use) {
        use.hand(InteractionHand.MAIN_HAND);
        use.rotation(new Rotation(0.0F, 0.0F));
    }

    private static void teleport(PlayerPosition position) {
        position.id(RETURN);
        position.position(STANDING);
        position.motion(Vector3d.of(0.0, 0.0, 0.0));
        position.rotation(new Rotation(0.0F, 0.0F));
        position.relatives(Set.of());
    }

    // the position and the rotation are left out before 26.3
    private static void accept(AcceptTeleportation accept, int id) {
        accept.id(id);
        accept.position(STANDING);
        accept.rotation(new Rotation(0.0F, 0.0F));
    }

    private void clear() {
        toClient.clear();
        toServer.clear();
    }

    private static RookPlayer player(RecordedConnection connection) {
        return Objects.requireNonNull(connection.player());
    }

    private static boolean exempt(RecordedConnection connection) {
        return !player(connection).exemptions().active(0).isEmpty();
    }

    private static final class CountedOutput implements DirectOutput {

        private int packets;

        @Override
        public void clientbound(byte[] packet) {}

        @Override
        public void serverbound(byte[] packet) {
            packets++;
        }

        @Override
        public void closed(Origin by, @Nullable String reason) {}
    }
}
