/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.check.impl.block.fastbreak.FastBreakSpeed;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static ac.rook.core.player.action.block.dig.DigSession.X;
import static ac.rook.core.player.action.block.dig.DigSession.Y;
import static ac.rook.core.player.action.block.dig.DigSession.Z;
import static org.assertj.core.api.Assertions.assertThat;

// ClientPacketListener.handleMovePlayer aborts a break since 26.3, and the tick behind it goes on with the same block
class DigOverTeleportTest {

    private static final int DIRT_TICKS = 15;
    private static final int TICKS_BEFORE = 6;
    private static final Vector3d AT = Vector3d.of(0.5, 64.0, 0.5);

    private final DigSession session = new DigSession(Release.V26_3);

    @Test
    void theTickOfTheTeleportCounts() {
        dig();
        teleport();
        session.abort(X, Y, Z);
        finishIn(DIRT_TICKS);

        assertThat(session.level(FastBreakSpeed.INFO)).isZero();
    }

    @Test
    void aTickLessIsTooFast() {
        dig();
        teleport();
        session.abort(X, Y, Z);
        finishIn(DIRT_TICKS - 1);

        assertThat(session.level(FastBreakSpeed.INFO)).isEqualTo(1);
    }

    @Test
    void theTicksAheadOfTheTeleportAreGone() {
        dig();
        teleport();
        session.abort(X, Y, Z);
        finishIn(DIRT_TICKS - TICKS_BEFORE);

        assertThat(session.level(FastBreakSpeed.INFO)).isEqualTo(1);
    }

    @Test
    void theTickOfAnyOtherAbortDoesNotCount() {
        dig();
        session.abort(X, Y, Z);
        finishIn(DIRT_TICKS);

        assertThat(session.level(FastBreakSpeed.INFO)).isEqualTo(1);
    }

    private void dig() {
        session.placed(X, Y, Z, BlockType.DIRT);
        session.startBreak();
        for (int tick = 1; tick < TICKS_BEFORE; tick++) {
            session.breakingTick();
        }
    }

    private void teleport() {
        Rotation looking = DigSession.AT_DIRT;
        session.world()
                .confirmed(() -> session.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                    teleport.id(1);
                    teleport.position(AT);
                    teleport.motion(Vector3d.ZERO);
                    teleport.rotation(looking);
                    teleport.relatives(Set.of());
                }));
        session.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(AT);
            accept.rotation(looking);
        });
    }

    private void finishIn(int ticks) {
        for (int tick = 1; tick <= ticks; tick++) {
            if (tick == ticks) {
                session.finish(X, Y, Z, Direction.NORTH);
            }
            session.breakingTick();
        }
    }
}
