/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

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

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// a client that plays on and holds back what it received
class SilentClientTest {

    private static final Vector3d SPAWN = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);
    private static final int MEASURED_TICKS = 200;
    private static final int SLOW = 18; // ticks, longer than the 500 ms a fast connection gets
    private static final int HOLDS_EVERYTHING = Integer.MAX_VALUE;

    private final LimitLog log = new LimitLog();
    private final CheckRegistry registry = new CheckRegistry(List.of());
    private final ConfigHolder config = new ConfigHolder(config(Map.of("connection.pause-outbound", "false")));
    private final PlaySession session = session();
    private final WorldSession world = new WorldSession(session);
    private int received;

    @Test
    void aSlowConnectionThatReceivesAKnockbackInItsUsualTimeIsLeftAlone() {
        join(SLOW);

        knockback();
        play(60, SLOW, true);

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aKnockbackHeldLongerThanTheConnectionExplainsSetsBackOnce() {
        join(0);

        knockback();
        play(10, HOLDS_EVERYTHING, true);
        assertThat(log.alerted()).isEmpty();

        play(6, HOLDS_EVERYTHING, true);
        assertThat(log.alerted()).singleElement().asString().startsWith("DELAYED_KNOCKBACK SETBACK no response for ");
    }

    @Test
    void aKnockbackIsNotHeldBackByStandingStill() {
        join(0);

        knockback();
        play(16, HOLDS_EVERYTHING, false);

        assertThat(log.alerted()).singleElement().asString().startsWith("DELAYED_KNOCKBACK SETBACK no response for ");
    }

    @Test
    void movingOnWithoutAChangeOfTheMovementSetsBackOnce() {
        join(0);

        fly();
        play(10, HOLDS_EVERYTHING, true);
        assertThat(log.alerted()).isEmpty();

        play(6, HOLDS_EVERYTHING, true);
        assertThat(log.alerted()).singleElement().asString().startsWith("DELAYED_UPDATE SETBACK no response for ");
    }

    @Test
    void whoStandsStillWithoutAChangeOfTheMovementIsLeftAlone() {
        join(0);

        fly();
        play(16, HOLDS_EVERYTHING, false);

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void movingOnThroughThreeSecondsOfSilenceSetsBackOnce() {
        join(0);

        play(58, HOLDS_EVERYTHING, true);
        assertThat(log.alerted()).isEmpty();
        play(40, HOLDS_EVERYTHING, true);
        assertThat(log.alerted()).singleElement().asString().startsWith("LAG_SPIKE SETBACK no response for ");
    }

    @Test
    void whoStandsStillThroughThreeSecondsOfSilenceIsLeftAlone() {
        join(0);

        play(98, HOLDS_EVERYTHING, false);

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void withTheLimitsOffNothingSetsBack() {
        config.swap(config(Map.of("connection.mitigate", "false")));
        join(0);

        knockback();
        play(98, HOLDS_EVERYTHING, true);

        assertThat(log.alerted()).isEmpty();
    }

    private void join(int latency) {
        world.confirmed(() -> world.groundChunk(0, 0));
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(SPAWN);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(LOOKING);
            teleport.relatives(Set.of());
        });
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(SPAWN);
            accept.rotation(LOOKING);
        });
        received = session.pings().size();
        play(MEASURED_TICKS, latency, true);
        assertThat(log.alerted()).isEmpty();
    }

    // ticks of a client that receives a ping this many ticks after it was sent
    private void play(int ticks, int latency, boolean moves) {
        for (int tick = 0; tick < ticks; tick++) {
            world.serverTick(() -> {});
            while (session.pings().size() - received > 2L * latency) {
                session.pong(session.pings().get(received++));
            }
            if (moves) {
                world.standAt(SPAWN.x(), SPAWN.y(), SPAWN.z());
            } else {
                session.tickEnd();
            }
        }
    }

    private void knockback() {
        world.serverTick(() -> session.sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
            packet.entityId(session.player().user().entityId());
            packet.motion(Vector3d.of(0.4, 0.4, 0.0));
        }));
    }

    private void fly() {
        world.serverTick(() -> session.sendToClient(Play.Clientbound.PLAYER_ABILITIES, abilities -> {
            abilities.canFly(true);
            abilities.flying(true);
            abilities.flyingSpeed(0.05F);
            abilities.walkingSpeed(0.1F);
        }));
    }

    private PlaySession session() {
        return new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), log, log, true);
    }

    private RookConfig config(Map<String, String> settings) {
        return RookConfig.of(registry, settings);
    }
}
