/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// ClientLevel.syncBlockState puts the player back where they broke a block that the server removes after its ack, and
// LocalPlayer.aiStep pushes them out of the one they placed there since
class PushAfterPutBackTest {

    private static final double X = 0.5;
    private static final double Y = 64.0;
    private static final double AT_BLOCK = DigSession.Z - 0.3F;
    private static final int BREAK = 2; // the sequence of its last click
    private static final double PUSH = 0.1;
    private static final double GROUND_DRAG = 0.6F * 0.91F;

    private final DigSession dig = new DigSession(Release.V1_21_11);

    @Test
    void theirOwnBlockPushesThemOut() {
        walkIntoLateBreak(true);

        assertThat(move(X + PUSH).hasOffset()).isFalse();
        assertThat(move(X + PUSH + PUSH * GROUND_DRAG).hasOffset()).isFalse();
    }

    @Test
    void nothingPushesThemWithoutIt() {
        walkIntoLateBreak(false);

        assertThat(move(X + PUSH).hasOffset()).isTrue();
    }

    private void walkIntoLateBreak(boolean placeBehind) {
        dig.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.DIRT);
        dig.hotbar(0, ItemType.STONE);
        dig.standAt(X, Y, AT_BLOCK);
        dig.breakIn(16);
        for (double z = AT_BLOCK; z < DigSession.Z + 0.6; z += 0.2) {
            dig.standAt(X, Y, z);
        }
        if (placeBehind) {
            dig.look(new Rotation(180.0F, 60.0F));
            dig.tickEnd();
            dig.use(DigSession.X, DigSession.Y - 1, DigSession.Z - 1, Direction.UP);
            dig.swing();
            dig.tickEnd();
        }
        dig.world().confirmed(() -> {
            dig.session().sendToClient(Play.Clientbound.BLOCK_CHANGED_ACK, ack -> ack.sequence(BREAK));
            dig.world().block(DigSession.X, DigSession.Y, DigSession.Z, BlockType.AIR);
        });
    }

    private SimulationResult move(double x) {
        dig.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, Y, AT_BLOCK));
            move.onGround(true);
        });
        dig.session().tickEnd();
        return dig.player().simulation().result();
    }
}
