/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPositionRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerStatusOnly;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

// the bytes the trackers and the check dispatch allocate for each move packet and each tick end, with the packets
// decoded already: nothing
class PositionAllocationTest {

    private static final int TICKS = 20_000;
    private static final int ROUNDS = 3;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aMovePacketAndATickEndAllocateNothing() {
        PlaySession session = new PlaySession(Release.V26_4);
        RookPlayer player = session.player();
        MovePlayerPositionRotation positionRotation = session.packet(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(1.0, 64.0, 2.0));
            move.rotation(new Rotation(10.0F, 5.0F));
        });
        MovePlayerPosition position =
                session.packet(Play.Serverbound.MOVE_PLAYER_POS, move -> move.position(Vector3d.of(1.5, 64.0, 2.0)));
        MovePlayerRotation rotation =
                session.packet(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(12.0F, 5.0F)));
        MovePlayerStatusOnly status = session.packet(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, _ -> {});
        long[] rounds = new long[ROUNDS + 1];
        session.onPlayerThread(_ -> {
            for (int tick = 0; tick < TICKS * rounds.length; tick++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                PositionTracker tracker = player.trackers().position();
                tracker.movePlayerPositionRotation(positionRotation);
                player.checks().position(positionRotation.x(), positionRotation.y(), positionRotation.z(), tick);
                player.checks().rotation(positionRotation.rotation(), tick);
                tracker.movePlayerPosition(position);
                player.checks().position(position.x(), position.y(), position.z(), tick);
                tracker.movePlayerRotation(rotation, TriState.FALSE);
                player.checks().rotation(rotation.rotation(), tick);
                tracker.movePlayerStatusOnly(status);
                tracker.tickEnd(true);
                long after = threads.getCurrentThreadAllocatedBytes();
                rounds[tick / TICKS] += after - before;
            }
        });
        // the first round warms up. What a tick allocates it allocates in every round, and what the JVM allocates on
        // this thread once, as it compiles the loop again, it does not
        long least = Arrays.stream(rounds).skip(1).min().orElseThrow();
        System.out.println("Four move packets and a tick end: " + (double) least / TICKS + " bytes a tick");

        assertThat(least).isZero();
    }
}
