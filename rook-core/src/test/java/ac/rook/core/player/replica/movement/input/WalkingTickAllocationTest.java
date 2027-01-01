/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.input;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.Trackers;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPositionRotation;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class WalkingTickAllocationTest {

    private static final int TICKS = 4_000;
    private static final int WARM_UP = 5;
    private static final int ROUNDS = 10;
    private static final long TICK_NANOS = 50_000_000L;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aMovePacketAnInputPacketAndTheTrackersOfATickEndAllocateNothing() {
        PlaySession session = new PlaySession(Release.V26_4);
        RookPlayer player = session.player();
        MovePlayerPositionRotation move = session.packet(Play.Serverbound.MOVE_PLAYER_POS_ROT, packet -> {
            packet.position(Vector3d.of(1.0, 64.0, 2.0));
            packet.rotation(new Rotation(10.0F, 5.0F));
        });
        PlayerInput[] inputs = {
            session.packet(Play.Serverbound.PLAYER_INPUT, packet -> packet.input(Input.EMPTY.withForward(true))),
            session.packet(
                    Play.Serverbound.PLAYER_INPUT,
                    packet -> packet.input(Input.EMPTY.withForward(true).withSprint(true)))
        };
        long[] rounds = new long[WARM_UP + ROUNDS];
        session.onPlayerThread(_ -> {
            for (int tick = 0; tick < TICKS * rounds.length; tick++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                walk(player, move, inputs[tick % inputs.length], tick * TICK_NANOS);
                long after = threads.getCurrentThreadAllocatedBytes();
                rounds[tick / TICKS] += after - before;
            }
        });
        // a tick that allocates does so in every round, and the JVM once as it compiles
        long least = Arrays.stream(rounds).skip(WARM_UP).min().orElseThrow();
        System.out.println("A walking tick: " + (double) least / TICKS + " bytes a tick");

        assertThat(least).isZero();
    }

    private static void walk(RookPlayer player, MovePlayerPositionRotation move, PlayerInput input, long nanos) {
        Trackers trackers = player.trackers();
        trackers.input().playerInput(input);
        trackers.position().movePlayerPositionRotation(move);
        player.checks().position(move.x(), move.y(), move.z(), nanos);
        player.checks().rotation(move.rotation(), nanos);
        trackers.attack().tickEnd(0);
        read(player);
        player.ticks().runQueued();
        trackers.flags().tickEnd();
        trackers.position().tickEnd(true);
        trackers.vehicleMove().tickEnd(true);
        trackers.velocity().tickEnd();
    }

    private static void read(RookPlayer player) {
        player.keys().down(Input::forward);
        player.flags().sprinting().is(true);
        player.inventory().usingItem().using();
        player.effects().has(MobEffect.JUMP_BOOST);
        player.attributes().max(Attribute.MOVEMENT_SPEED);
        player.velocities().count();
    }
}
