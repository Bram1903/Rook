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
import ac.rook.core.simulation.result.UncheckedReason;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// a client with a mod that flies and walks faster than vanilla
class FlyingTest {

    private static final double GROUND = 64.0;
    private static final double FAST = 3.0;
    private static final double FLOWN_OFF = 0.42F; // LivingEntity.jumpFromGround

    private final CheckRegistry registry = new CheckRegistry(List.of());

    private WorldSession world;
    private PlaySession session;
    private double x;
    private double y;

    @Test
    void anAllowedFlightIsNotCheckedWithTheSettingOff() {
        join(false);
        letFly(true);
        startFlying();

        for (int tick = 0; tick < 10; tick++) {
            assertThat(moveFast(false).uncheckedReason()).isEqualTo(UncheckedReason.FLYING);
        }
    }

    @Test
    void anAllowedFlightIsCheckedByDefault() {
        join(true);
        letFly(true);
        startFlying();

        assertThat(impossible(5, false)).isTrue();
    }

    @Test
    void aFlightTheServerDidNotAllowIsCheckedWithTheSettingOff() {
        join(false);
        startFlying();

        assertThat(impossible(5, false)).isTrue();
    }

    @Test
    void whoMayFlyAndWalksIsCheckedWithTheSettingOff() {
        join(false);
        letFly(true);

        assertThat(impossible(5, true)).isTrue();
    }

    @Test
    void whoSaysToFlyOnTheGroundIsCheckedWithTheSettingOff() {
        join(false);
        letFly(true);
        flying(true);

        assertThat(impossible(5, true)).isTrue();
    }

    @Test
    void aFlightTheServerEndedIsCheckedBeforeTheClientConfirmsIt() {
        join(false);
        letFly(true);
        startFlying();
        moveFast(false);
        world.serverTick(() -> abilities(false));

        assertThat(impossible(5, false)).isTrue();
    }

    private boolean impossible(int ticks, boolean onGround) {
        boolean impossible = false;
        for (int tick = 0; tick < ticks; tick++) {
            impossible |= moveFast(onGround).impossible();
        }
        return impossible;
    }

    private SimulationResult moveFast(boolean onGround) {
        x += FAST;
        return move(onGround);
    }

    private void startFlying() {
        y += FLOWN_OFF;
        move(false);
        flying(true);
    }

    private SimulationResult move(boolean onGround) {
        session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, y, 0.5));
            move.onGround(onGround);
        });
        session.tickEnd();
        return session.player().simulation().result();
    }

    private void flying(boolean flying) {
        session.send(Play.Serverbound.PLAYER_ABILITIES, abilities -> abilities.flying(flying));
    }

    private void letFly(boolean allowed) {
        world.confirmed(() -> abilities(allowed));
    }

    private void abilities(boolean mayFly) {
        session.sendToClient(Play.Clientbound.PLAYER_ABILITIES, abilities -> {
            abilities.canFly(mayFly);
            abilities.flyingSpeed(0.05F);
            abilities.walkingSpeed(0.1F);
        });
    }

    private void join(boolean simulatesFlying) {
        RookConfig config =
                RookConfig.of(registry, Map.of("movement.simulate-flying", Boolean.toString(simulatesFlying)));
        session = new PlaySession(Release.V26_2, registry, new ConfigHolder(config), ViolationListener.none());
        world = new WorldSession(session);
        x = 0.5;
        y = GROUND;
        world.confirmed(() -> {
            for (int chunk = -1; chunk < 5; chunk++) {
                world.groundChunk(chunk, -1);
                world.groundChunk(chunk, 0);
            }
        });
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(Vector3d.of(x, y, 0.5));
            teleport.motion(Vector3d.ZERO);
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        });
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(Vector3d.of(x, y, 0.5));
            accept.rotation(new Rotation(0.0F, 0.0F));
        });
        for (int tick = 0; tick < 5; tick++) {
            world.confirmed(() -> {});
            world.standAt(x, y, 0.5);
        }
        assertThat(session.player().simulation().result().checked()).isTrue();
    }
}
