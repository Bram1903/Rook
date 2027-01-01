/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// TntBlock.useItemOn, where the client removes the block itself through 1.21.4
class PrimedTntTest {

    private static final int HOTBAR = 36;
    private static final int X = 5;
    private static final int Y = 64;
    private static final int Z = 5;
    private static final Rotation AT_SIDE = new Rotation(90.0F, 75.0F);

    @Test
    void anOlderClientWalksIntoItAtOnce() {
        assertThat(entersTnt(Release.V1_21_4, ItemType.FLINT_AND_STEEL)).isFalse();
    }

    @Test
    void anotherItemLeavesItThere() {
        assertThat(entersTnt(Release.V1_21_4, ItemType.STONE)).isTrue();
    }

    @Test
    void aNewerClientWaitsForTheServer() {
        assertThat(entersTnt(Release.V1_21_5, ItemType.FLINT_AND_STEEL)).isTrue();
    }

    private static boolean entersTnt(Release release, ItemType item) {
        WorldSession world = new WorldSession(release);
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> world.block(X, Y, Z, BlockType.TNT));
        world.confirmed(
                () -> world.setSlot(0, HOTBAR, world.player().user().data().itemStack(item, 1)));
        world.standAt(X + 1.3, Y, Z + 0.5);
        move(world, X + 1.3);
        world.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(
                    BlockHitResult.of(new BlockPosition(X, Y, Z), Direction.EAST, new Vector3f(1.0F, 0.5F, 0.5F)));
            use.sequence(1);
        });
        world.session().swing(release);
        move(world, X + 1.25);
        return world.player().simulation().result().tick().collision().entered();
    }

    private static void move(WorldSession world, double x) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(x, Y, Z + 0.5));
            move.rotation(AT_SIDE);
            move.onGround(true);
        });
        world.session().tickEnd();
    }
}
