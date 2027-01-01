/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.result.offset.OffsetType;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// MouseHandler.onScroll sets the speed a spectator flies at, which the client keeps in the game mode after it
class ScrolledFlightTest {

    private static final double START = 80.0;
    private static final float SENT = 0.05F;
    private static final float SLOWER = 0.025F;
    private static final float MAX_SPEED = 0.2F;
    private static final double RISE = 3.0; // LocalPlayer.aiStep
    private static final double DRAG = 0.6; // Player.travel
    private static final int TICKS = 8;

    private WorldSession world;
    private PlaySession session;
    private double y = START;
    private double rise;

    @Test
    void theSpeedTheServerSentFits() {
        assertThat(impossible(SENT)).isFalse();
    }

    @Test
    void anotherSpeedIsImpossibleForWhoWasNoSpectator() {
        assertThat(impossible(SLOWER)).isTrue();
    }

    @Test
    void whoWasASpectatorKeepsASlowerSpeed() {
        spectate();

        assertThat(impossible(SLOWER)).isFalse();
    }

    @Test
    void whoWasASpectatorKeepsTheMaxSpeed() {
        spectate();

        assertThat(impossible(MAX_SPEED)).isFalse();
    }

    @Test
    void whoWasASpectatorFliesNoFasterThanAScrollSets() {
        spectate();

        assertThat(impossible(MAX_SPEED * 1.5F)).isTrue();
    }

    @Test
    void theSpeedEndsWithTheAbilitiesTheServerSends() {
        spectate();
        world.confirmed(this::abilities);

        assertThat(impossible(SLOWER)).isTrue();
    }

    @Test
    void theSpeedStaysWhileTheClientMayNotHaveTheAbilities() {
        spectate();
        world.serverTick(this::abilities);

        assertThat(impossible(SLOWER)).isFalse();
    }

    @Test
    void aSpectatorScrollsAgainAfterTheAbilities() {
        world.confirmed(() -> list(GameMode.SPECTATOR));
        world.confirmed(this::abilities);
        world.confirmed(() -> list(GameMode.ADVENTURE));

        assertThat(impossible(SLOWER)).isFalse();
    }

    @Test
    void aWrongMoveAsTheClientTurnsSpectatorIsNoKnockback() {
        world.confirmed(() -> list(GameMode.SPECTATOR));

        rise = 1.0;
        SimulationResult result = move();

        assertThat(result.impossible()).isTrue();
        assertThat(result.details().type()).isEqualTo(OffsetType.FLY);
    }

    private void spectate() {
        world.confirmed(() -> list(GameMode.SPECTATOR));
        world.confirmed(() -> list(GameMode.ADVENTURE));
    }

    private boolean impossible(float speed) {
        session.send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withJump(true)));
        boolean impossible = false;
        for (int tick = 0; tick < TICKS; tick++) {
            rise = rise * DRAG + speed * RISE;
            impossible |= move().impossible();
        }
        return impossible;
    }

    private SimulationResult move() {
        y += rise;
        session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, y, 0.5));
            move.onGround(false);
        });
        session.tickEnd();
        SimulationResult result = session.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }

    private void list(GameMode mode) {
        session.sendPlayerInfo(
                session.player().user().uniqueId(),
                mode,
                PlayerInfoUpdate.Action.ADD_PLAYER,
                PlayerInfoUpdate.Action.UPDATE_GAME_MODE);
    }

    private void abilities() {
        session.sendToClient(Play.Clientbound.PLAYER_ABILITIES, abilities -> {
            abilities.canFly(true);
            abilities.flying(true);
            abilities.flyingSpeed(SENT);
            abilities.walkingSpeed(0.1F);
        });
    }

    @BeforeEach
    void join() {
        CheckRegistry registry = new CheckRegistry(List.of());
        ConfigHolder config = new ConfigHolder(RookConfig.of(registry, Map.of()));
        session = new PlaySession(Release.V26_2, registry, config, ViolationListener.none());
        world = new WorldSession(session);
        world.confirmed(() -> {
            for (int chunk = -1; chunk < 2; chunk++) {
                world.groundChunk(chunk, -1);
                world.groundChunk(chunk, 0);
            }
            abilities();
        });
        Vector3d start = Vector3d.of(0.5, START, 0.5);
        Rotation looking = new Rotation(0.0F, 0.0F);
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(start);
            teleport.motion(Vector3d.ZERO);
            teleport.rotation(looking);
            teleport.relatives(Set.of());
        });
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(start);
            accept.rotation(looking);
        });
        for (int tick = 0; tick < 5; tick++) {
            world.confirmed(() -> {});
            move();
        }
    }
}
