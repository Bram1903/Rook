/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.ground;

import ac.rook.core.state.TriState;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// VoxelShape.collideX stops a player inside a shape at its lines, as after a teleport into a cauldron
class InsideShapeGroundTest {

    private static final double SIDE = 9.0;
    private static final double LINE = 66.25; // AbstractCauldronBlock.SHAPE_INSIDE, its lower end
    private static final double HALF_WIDTH = (double) 0.6F / 2.0; // Player.STANDING_DIMENSIONS

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void theLastBitOfAShapeStillCarries() {
        assertThat(groundInside(0.0014).canBeTrue()).isTrue();
    }

    @Test
    void aShapeBesideThePlayerDoesNot() {
        assertThat(groundInside(0.0)).isEqualTo(TriState.FALSE);
    }

    private TriState groundInside(double depth) {
        Vector3d at = Vector3d.of(0.5, LINE, SIDE + HALF_WIDTH - depth);
        world.confirmed(() -> {
            world.groundChunk(0, 0);
            world.block(0, 66, 8, BlockType.CAULDRON);
        });
        world.standAt(0.5, 64.0, 12.5);
        world.standAt(0.5, 64.0, 12.5);
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(at);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        }));
        world.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(at);
            move.rotation(new Rotation(0.0F, 0.0F));
        });
        world.session().tickEnd();
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(at);
            move.onGround(true);
        });
        return world.player().simulation().onGround().valid();
    }
}
