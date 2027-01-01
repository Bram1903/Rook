/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleMoveAllocationTest {

    private static final int TICKS = 20_000;
    private static final int ROUNDS = 3;
    private static final int PLAYER = 1;
    private static final int BOAT = 2;
    private static final int ZOMBIE = 3;
    private static final long BOX_BYTES = 64;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aVehicleMoveAndATickEndAllocateNothingAndASeatOnlyItsBox() {
        EntitySession session = new EntitySession(Release.V26_4);
        session.receive(session.add(BOAT, EntityType.OAK_BOAT, 0.5, 64.0, 0.5));
        session.receive(session.add(ZOMBIE, EntityType.ZOMBIE, 0.5, 64.0, 0.5));
        session.receive(session.passengers(BOAT, PLAYER, ZOMBIE));
        session.tickEnds(1);
        ServerboundMoveVehicle[] moves = new ServerboundMoveVehicle[4];
        for (int index = 0; index < moves.length; index++) {
            double x = 0.5 + index * 0.25;
            float yaw = index * 30.0F;
            moves[index] = session.world().session().packet(Play.Serverbound.MOVE_VEHICLE, move -> {
                move.position(Vector3d.of(x, 64.0, 0.5));
                move.rotation(new Rotation(yaw, 0.0F));
            });
        }
        long[] moveBytes = new long[ROUNDS + 1];
        long[] seatBytes = new long[ROUNDS + 1];
        TrackedEntity zombie = session.entity(ZOMBIE);
        session.world().session().onPlayerThread(player -> {
            VehicleMoveTracker tracker = player.trackers().vehicleMove();
            for (int tick = 0; tick < TICKS * moveBytes.length; tick++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                tracker.moveVehicle(moves[tick % moves.length]);
                tracker.tickEnd(true);
                long moved = threads.getCurrentThreadAllocatedBytes();
                zombie.boundingBox();
                player.vehicle().seat(player.ticks().count() + 1);
                long after = threads.getCurrentThreadAllocatedBytes();
                moveBytes[tick / TICKS] += moved - before;
                seatBytes[tick / TICKS] += after - moved;
            }
        });
        long move = leastRound(moveBytes);
        long seats = leastRound(seatBytes);
        System.out.println("A vehicle move and a tick end: " + (double) move / TICKS + " bytes, two seats "
                + (double) seats / TICKS + " bytes");

        assertThat(move).isZero();
        assertThat(seats).isEqualTo(BOX_BYTES * TICKS);
    }

    // the first round warms up, and the JVM allocates on this thread once as it compiles a class with strings
    private static long leastRound(long[] rounds) {
        return Arrays.stream(rounds).skip(1).min().orElseThrow();
    }
}
