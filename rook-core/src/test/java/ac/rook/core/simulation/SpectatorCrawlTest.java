/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.PlaySession;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// Player.updatePlayerPose stands a spectator up, also one that crawled under a block before
class SpectatorCrawlTest {

    private static final int GROUND = 64;
    private static final double INPUT = 0.02 * 0.98; // Player.getFlyingSpeed, LocalPlayer.modifyInput
    private static final double WALK = 0.1 * 0.98;
    private static final int TICKS = 6;

    private final PlaySession session = new PlaySession(Release.V1_21_11);
    private final WorldSession world = new WorldSession(session);

    @Test
    void whoCrawledIsNotSlowedAsASpectator() {
        crawl();
        world.confirmed(() -> list(GameMode.SPECTATOR));
        double y = GROUND;
        double z = 0.5;
        double fall = 0.0; // LocalPlayer.onGameModeChanged
        double speed = 0.0;
        boolean impossible = false;
        for (int tick = 0; tick < TICKS; tick++) {
            y -= fall;
            z += speed;
            impossible |= isImpossible(y, z, false);
            fall = (fall + 0.08) * 0.98;
            speed = speed * 0.91 + INPUT;
            hold(Input.EMPTY.withForward(true)); // from the second tick, whose pose the first one chose
        }
        assertThat(impossible).isFalse();
    }

    @Test
    void whoStillCrawlsIsSlowed() {
        crawl();
        hold(Input.EMPTY.withForward(true));

        assertThat(isImpossible(GROUND, 0.5 + WALK, true)).isTrue();
    }

    private void crawl() {
        world.confirmed(() -> {
            world.groundChunk(0, 0);
            world.block(0, GROUND + 1, 0, BlockType.STONE);
            world.block(0, GROUND + 1, 1, BlockType.STONE);
        });
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        session.tickEnd();
        Vector3d start = Vector3d.of(0.5, GROUND, 0.5);
        world.confirmed(() -> session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(start);
            teleport.motion(Vector3d.ZERO);
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        }));
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        session.send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(start);
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        for (int tick = 0; tick < TICKS; tick++) {
            isImpossible(GROUND, 0.5, true);
        }
    }

    private void hold(Input keys) {
        session.send(Play.Serverbound.PLAYER_INPUT, input -> input.input(keys));
    }

    private boolean isImpossible(double y, double z, boolean onGround) {
        session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, y, z));
            move.onGround(onGround);
        });
        session.tickEnd();
        return session.player().simulation().result().impossible();
    }

    private void list(GameMode mode) {
        session.sendPlayerInfo(session.player().user().uniqueId(), mode, Action.ADD_PLAYER, Action.UPDATE_GAME_MODE);
    }
}
