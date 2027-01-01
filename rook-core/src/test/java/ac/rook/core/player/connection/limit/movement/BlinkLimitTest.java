/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

import ac.rook.core.LabelledClient;
import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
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

class BlinkLimitTest {

    private static final int SECOND = 20;
    private static final double SPRINT_JUMP = 0.36;
    private static final Vector3d SPAWN = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);

    private final CheckRegistry registry = new CheckRegistry(List.of());
    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
    private final LimitLog log = new LimitLog();
    private final PlaySession session =
            new PlaySession(Release.V26_4, registry, config, ViolationListener.none(), log, log, true);
    private final WorldSession world = new WorldSession(session);
    private final LabelledClient client = new LabelledClient(session);
    private double x = SPAWN.x();

    // Minecraft.runTick catches up on ten ticks after a freeze
    @Test
    void theTenTicksOfAFrozenClientCount() {
        join();
        silence(SECOND);

        for (int tick = 0; tick < 10; tick++) {
            client.attack(5);
            move(SPRINT_JUMP);
        }

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void aHitPastTheTenthTickIsCancelled() {
        join();
        silence(SECOND);

        for (int tick = 0; tick < 10; tick++) {
            move(0.0);
        }
        assertThat(log.alerted()).isEmpty();
        move(0.0);
        client.attack(5);
        move(0.0);

        assertThat(log.alerted()).containsExactly("BLINK ATTACK too many ticks at once");
        assertThat(log.reasons()).containsExactly(CancelReason.of(Limit.BLINK));
    }

    @Test
    void whoWentTooFarInThemIsSetBackToWhereTheyBegan() {
        join();
        silence(SECOND);

        for (int tick = 0; tick < 13; tick++) {
            move(SPRINT_JUMP);
        }

        assertThat(log.alerted()).containsExactly("BLINK SETBACK 4.7 blocks at once");
        assertThat(session.player().simulation().setback().current().running()).isTrue();
    }

    @Test
    void whoStandsStillIsNot() {
        join();
        silence(SECOND);

        for (int tick = 0; tick < SECOND; tick++) {
            move(0.0);
        }

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void ticksThatCameLateWithAServerThatStoodStillCount() {
        join();
        for (int tick = 0; tick < SECOND; tick++) {
            world.advanceTick();
        }
        world.serverTick(() -> {});

        for (int tick = 0; tick < SECOND; tick++) {
            client.attack(5);
            move(SPRINT_JUMP);
        }

        assertThat(log.alerted()).isEmpty();
    }

    @Test
    void zeroTicksLiftsTheLimit() {
        config.swap(RookConfig.of(registry, Map.of("connection.max-blink-ticks", "0")));
        join();
        silence(SECOND);

        for (int tick = 0; tick < SECOND; tick++) {
            client.attack(5);
            move(SPRINT_JUMP);
        }

        assertThat(log.alerted()).isEmpty();
    }

    private void join() {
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
        for (int tick = 0; tick < 2 * SECOND; tick++) {
            world.confirmed(() -> {});
            move(0.0);
        }
    }

    private void silence(int serverTicks) {
        for (int tick = 0; tick < serverTicks; tick++) {
            world.serverTick(() -> {});
        }
    }

    private void move(double distance) {
        x += distance;
        world.standAt(x, SPAWN.y(), SPAWN.z());
    }
}
