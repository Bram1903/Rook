/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle;

import ac.rook.core.PlaySession;
import ac.rook.core.entity.EntitySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.Trackers;
import ac.rook.core.player.replica.vehicle.mount.Mount;
import ac.rook.core.player.replica.vehicle.mount.state.HorseState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.input.Input;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class RidingTickAllocationTest {

    private static final int TICKS = 4_000;
    private static final int WARM_UP = 5;
    private static final int ROUNDS = 10;
    private static final int HORSE = 50;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aVehicleMoveAnInputPacketAndATickEndOfARiddenHorseAllocateNothing() {
        EntitySession entities = new EntitySession(Release.V26_4);
        PlaySession session = entities.world().session();
        RookPlayer player = session.player();
        entities.receive(entities.add(HORSE, EntityType.HORSE, 0.5, 64.0, 0.5));
        entities.receive(entities.passengers(HORSE, player.user().entityId()));
        ServerboundMoveVehicle move = session.packet(Play.Serverbound.MOVE_VEHICLE, packet -> {
            packet.position(Vector3d.of(0.5, 64.0, 1.5));
            packet.rotation(new Rotation(0.0F, 0.0F));
        });
        PlayerInput[] inputs = {
            session.packet(Play.Serverbound.PLAYER_INPUT, packet -> packet.input(Input.EMPTY.withForward(true))),
            session.packet(Play.Serverbound.PLAYER_INPUT, packet -> packet.input(Input.EMPTY))
        };
        long[] rounds = new long[WARM_UP + ROUNDS];
        session.onPlayerThread(_ -> {
            for (int tick = 0; tick < TICKS * rounds.length; tick++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                ride(player, move, inputs[tick % inputs.length]);
                long after = threads.getCurrentThreadAllocatedBytes();
                rounds[tick / TICKS] += after - before;
            }
        });
        // a tick that allocates does so in every round, and the JVM once as it compiles
        long least = Arrays.stream(rounds).skip(WARM_UP).min().orElseThrow();
        System.out.println("A riding tick: " + (double) least / TICKS + " bytes a tick");

        assertThat(least).isZero();
    }

    private static void ride(RookPlayer player, ServerboundMoveVehicle move, PlayerInput input) {
        Trackers trackers = player.trackers();
        trackers.vehicleMove().moveVehicle(move);
        trackers.input().playerInput(input);
        trackers.attack().tickEnd(0);
        read(player);
        player.ticks().runQueued();
        trackers.flags().tickEnd();
        trackers.position().tickEnd(false);
        trackers.vehicleMove().tickEnd(true);
        trackers.velocity().tickEnd();
        trackers.vehicleUpdate().tickEnd();
    }

    private static void read(RookPlayer player) {
        long tick = player.ticks().count() + 1;
        Mount horse = Objects.requireNonNull(
                Objects.requireNonNull(player.entities().entity(HORSE)).mount());
        horse.attributes().max(Attribute.MOVEMENT_SPEED);
        horse.attributes().min(Attribute.JUMP_STRENGTH);
        horse.effects().has(MobEffect.JUMP_BOOST);
        ((HorseState) horse.state()).standsStill(tick);
        player.vehicle().updates().count();
        player.vehicle().moves().paddles().sentIn();
        player.weather().isRaining();
        player.spinAttack().lastRelease().mayLaunch();
        player.spinAttack().autoSpinAttack().is(true);
        player.glider().canGlideUsingEquipment();
        player.fireworkRockets().maxAttached();
        player.abilities().mayFly().is(true);
    }
}
