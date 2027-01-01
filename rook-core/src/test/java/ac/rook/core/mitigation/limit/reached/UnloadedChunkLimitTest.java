/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit.reached;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UnloadedChunkLimitTest {

    private static final Vector3d SPAWN = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);

    private final LimitLog log = new LimitLog();

    @Test
    void aMoveOnBlocksOfAnotherVisitNeverReachesTheServerAndFlagsNothing() {
        WorldSession world = session(Map.of());
        spawn(world);

        assertThat(reaches(world, 0.9)).isFalse();
        assertThat(flags(world)).isZero();
        assertThat(log.alerted()).singleElement().asString().startsWith("UNLOADED_CHUNK SETBACK");
    }

    @Test
    void neitherDoesOneBeforeTheClientIsBack() {
        WorldSession world = session(Map.of());
        spawn(world);
        reaches(world, 0.9);
        world.confirmed(() -> sendGround(world));

        assertThat(reaches(world, 1.1)).isFalse();
        assertThat(reaches(world, 1.3)).isFalse();
        assertThat(flags(world)).isZero();
    }

    @Test
    void aClientThatHoldsThePongOfTheChunkGetsNowhere() {
        WorldSession world = session(Map.of());
        spawn(world);
        world.serverTick(() -> sendGround(world));

        for (int tick = 1; tick <= 10; tick++) {
            assertThat(reaches(world, 0.5 + tick)).isFalse();
        }
    }

    @Test
    void aWrongMoveFlagsOnceTheChunkIsThere() {
        WorldSession world = session(Map.of());
        world.confirmed(() -> sendGround(world));
        spawn(world);
        reaches(world, 0.5);

        reaches(world, 3.0);

        assertThat(flags(world)).isPositive();
        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aWrongMoveThatIsNotCancelledFlags() {
        WorldSession off = session(Map.of("connection.mitigate", "false"));
        spawn(off);
        reaches(off, 0.9);
        assertThat(flags(off)).isPositive();

        log.cancels();
        WorldSession cancelled = session(Map.of());
        spawn(cancelled);
        reaches(cancelled, 0.9);
        assertThat(flags(cancelled)).isPositive();
    }

    private WorldSession session(Map<String, String> settings) {
        CheckRegistry registry = CheckRegistry.standard();
        return new WorldSession(new PlaySession(
                Release.V26_4,
                registry,
                new ConfigHolder(RookConfig.of(registry, settings)),
                ViolationListener.none(),
                log,
                true));
    }

    private static void sendGround(WorldSession world) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                world.groundChunk(x, z);
            }
        }
    }

    private static void spawn(WorldSession world) {
        world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(SPAWN);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(LOOKING);
            teleport.relatives(Set.of());
        });
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(SPAWN);
            accept.rotation(LOOKING);
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        world.session().tickEnd();
    }

    private static int flags(WorldSession world) {
        return world.player().violations().flags();
    }

    private static boolean reaches(WorldSession world, double x) {
        byte[] sent = world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, 64.0, 0.5));
            move.onGround(true);
        });
        world.session().tickEnd();
        return world.session().toServer().stream().anyMatch(packet -> Arrays.equals(packet, sent));
    }
}
