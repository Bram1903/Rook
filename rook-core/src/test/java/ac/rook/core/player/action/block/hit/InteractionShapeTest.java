/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// the eye is at 0.5 65.62 0.5, unless it stands elsewhere, and looks south
class InteractionShapeTest {

    private static final Rotation SOUTH = new Rotation(0.0F, 0.0F);
    private static final Rotation PAST_THE_EDGE = new Rotation(25.0F, 0.0F);
    private static final Vector3f AT_EYE_HEIGHT = new Vector3f(0.5F, 0.62F, 0.0F);

    @Test
    void aClosedShulkerBoxIsAFullBlock() {
        BlockHit hit = click(shulkerBox(), 65, 2, Direction.NORTH, AT_EYE_HEIGHT, SOUTH);
        assertThat(hit.hitsFace().isTrue() && !hit.pointOffFace()).isTrue();
        assertThat(click(shulkerBox(), 65, 2, Direction.SOUTH, AT_EYE_HEIGHT, SOUTH)
                        .faceHidden())
                .isTrue();
        Vector3f inside = new Vector3f(0.5F, 0.62F, 0.3F);
        assertThat(click(shulkerBox(), 65, 2, Direction.NORTH, inside, SOUTH).pointOffFace())
                .isTrue();
        assertThat(click(shulkerBox(), 65, 2, Direction.NORTH, AT_EYE_HEIGHT, PAST_THE_EDGE)
                        .hits()
                        .isFalse())
                .isTrue();
    }

    @Test
    void anOpeningShulkerBoxMayStickOut() {
        DigSession session = shulkerBox();
        session.world()
                .confirmed(() -> session.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
                    event.position(new BlockPosition(0, 65, 2));
                    event.eventType(1);
                    event.eventData(1);
                    event.blockType(BlockType.SHULKER_BOX);
                }));
        BlockHit hit = click(session, 65, 2, Direction.NORTH, new Vector3f(0.5F, 0.62F, -0.3F), PAST_THE_EDGE);
        assertThat(hit.hits().isTrue()).isTrue();
        assertThat(hit.missesFromPosition() || hit.lateOffFace() || hit.pointOffFace())
                .isFalse();
    }

    @Test
    void scaffoldingJustOutOfReachIsNotHit() {
        assertThat(click(session(65, 5, BlockType.SCAFFOLDING), 65, 5, Direction.NORTH, AT_EYE_HEIGHT, SOUTH)
                        .outOfReach())
                .isFalse();
        DigSession behind = session(65, 5, BlockType.SCAFFOLDING);
        behind.standAt(0.5, 64.0, 0.4);
        assertThat(click(behind, 65, 5, Direction.NORTH, AT_EYE_HEIGHT, SOUTH).outOfReach())
                .isTrue();
    }

    @Test
    void aComposterClickedIntoItsHollowNamesTheTop() {
        Rotation overTheRim = new Rotation(0.0F, 20.0F);
        Vector3f farWall = new Vector3f(0.5F, 0.7555F, 0.875F);
        BlockHit top = click(session(64, 2, BlockType.COMPOSTER), 64, 2, Direction.UP, farWall, overTheRim);
        assertThat(top.hitsFace().isTrue() && !top.pointOffFace()).isTrue();
        assertThat(click(session(64, 2, BlockType.COMPOSTER), 64, 2, Direction.SOUTH, farWall, overTheRim)
                        .faceHidden())
                .isTrue();
    }

    @Test
    void aHopperHidesOnlyTheFaceTurnedAway() {
        assertThat(clickedHopper(Direction.SOUTH).faceHidden()).isTrue();
        assertThat(clickedHopper(Direction.NORTH).faceHidden()).isFalse();
        assertThat(clickedHopper(Direction.WEST).faceHidden()).isFalse();
    }

    private static BlockHit clickedHopper(Direction face) {
        return click(session(65, 2, BlockType.HOPPER), 65, 2, face, AT_EYE_HEIGHT, SOUTH);
    }

    private static DigSession shulkerBox() {
        return session(65, 2, BlockType.SHULKER_BOX);
    }

    private static DigSession session(int y, int z, BlockType type) {
        DigSession session = new DigSession(Release.V1_21_11);
        session.placed(0, y, z, type);
        return session;
    }

    private static BlockHit click(DigSession session, int y, int z, Direction face, Vector3f point, Rotation look) {
        session.session().send(Play.Serverbound.USE_ITEM_ON, packet -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.hitResult(BlockHitResult.of(new BlockPosition(0, y, z), face, point));
        });
        BlockHit hit = session.player().blockHits().newest();
        session.look(look);
        session.tickEnd();
        return hit;
    }
}
