/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.recording.session.RecordedConnection;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class NoclipTest {

    private static final long TICK = TimeUnit.MILLISECONDS.toNanos(50);
    private static final Input FORWARD = Input.EMPTY.withForward(true);

    private final List<GameMode> modes = new ArrayList<>();

    @TempDir
    private Path folder;

    private RecordedConnection viewer;
    private ShownReplay replay;
    private UUID uniqueId;
    private int teleportId;
    private long now;

    @Test
    void isOnOnlyWhileABlockIsInTheWayOfAFlight() throws IOException {
        enter();
        at(8.5);
        assertThat(modes).containsExactly(GameMode.ADVENTURE);

        viewer.serverbound(Play.Serverbound.PLAYER_INPUT, keys -> keys.input(FORWARD));
        at(8.6);
        assertThat(modes).hasSize(1);
        at(9.0);
        assertThat(modes).last().isEqualTo(GameMode.SPECTATOR);
        at(11.5);
        viewer.serverbound(Play.Serverbound.PLAYER_INPUT, keys -> keys.input(Input.EMPTY));
        at(11.5);
        assertThat(modes).hasSize(2);

        at(12.4);
        at(12.4);
        assertThat(modes).last().isEqualTo(GameMode.ADVENTURE);
    }

    @Test
    void isOffForWhoStopsToFly() throws IOException {
        enter();
        at(11.5);
        assertThat(modes).last().isEqualTo(GameMode.SPECTATOR);

        viewer.serverbound(Play.Serverbound.PLAYER_ABILITIES, abilities -> abilities.flying(false));
        at(11.5);
        assertThat(modes).last().isEqualTo(GameMode.ADVENTURE);
    }

    private void enter() throws IOException {
        viewer = new RecordedConnection(folder, Release.V26_4);
        viewer.loginIntoPlay(Release.V26_4);
        uniqueId = viewer.player().user().uniqueId();
        viewer.rook().events(Position.CLIENT).after(Play.Clientbound.PLAYER_INFO_UPDATE, (packet, _) -> update(packet));
        viewer.rook()
                .events(Position.CLIENT)
                .after(Play.Clientbound.PLAYER_POSITION, (packet, _) -> teleportId = packet.id());
        replay = TestReplay.open(folder, viewer, TestLevel::load);
        new ReplayViewers(viewer.rook()).enter(viewer.player(), TestReplay.request(replay, new SilentServer()));
        viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        viewer.serverbound(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {});
        viewer.serverbound(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(teleportId);
            accept.position(TestLevel.STANDING);
            accept.rotation(new Rotation(0.0F, 0.0F));
        });
    }

    private void at(double z) throws IOException {
        viewer.serverbound(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(8.5, 64.0, z)));
        viewer.serverbound(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        replay.replay().advance(now += TICK);
    }

    private void update(PlayerInfoUpdate update) {
        update.entries().stream()
                .filter(entry -> entry.profileId().equals(uniqueId))
                .map(PlayerInfoUpdate.Entry::gameMode)
                .forEach(modes::add);
    }
}
