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
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// BlockTransformer.transformBlock, where the client changes the block itself since 26.3
class TransformedBlocksTest {

    private static final int HOTBAR = 36;
    private static final int X = 5;
    private static final int Y = 64;
    private static final int Z = 5;
    private static final double PATH_HEIGHT = 0.9375;

    @Test
    void aNewerClientSinksIntoThePathAtOnce() {
        assertThat(maySink(Release.V26_3, "netherite_shovel", BlockType.DIRT)).isTrue();
        assertThat(maySink(Release.V26_3, "netherite_hoe", BlockType.DIRT)).isTrue();
    }

    @Test
    void anOlderClientWaitsForTheServer() {
        assertThat(maySink(Release.V26_2, "netherite_shovel", BlockType.DIRT)).isFalse();
    }

    @Test
    void anotherItemOrBlockLeavesItAsItIs() {
        assertThat(maySink(Release.V26_3, "netherite_pickaxe", BlockType.DIRT)).isFalse();
        assertThat(maySink(Release.V26_3, "netherite_shovel", BlockType.GRAVEL)).isFalse();
        assertThat(maySink(Release.V26_3, "netherite_hoe", BlockType.PODZOL)).isFalse();
    }

    private static boolean maySink(Release release, String tool, BlockType block) {
        WorldSession world = new WorldSession(release);
        ItemType item = new ItemType(Identifier.withDefaultNamespace(tool));
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> world.block(X, Y, Z, block));
        world.confirmed(
                () -> world.setSlot(0, HOTBAR, world.player().user().data().itemStack(item, 1)));
        world.standAt(X + 0.5, Y + 1.0, Z + 0.5);
        move(world, Y + 1.0);
        world.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(BlockHitResult.of(new BlockPosition(X, Y, Z), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F)));
            use.sequence(1);
        });
        move(world, Y + PATH_HEIGHT);
        assertThat(world.player().simulation().result().checked()).isTrue();
        return !world.player().simulation().result().hasOffset();
    }

    private static void move(WorldSession world, double y) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(X + 0.5, y, Z + 0.5));
            move.rotation(new Rotation(0.0F, 90.0F));
            move.onGround(true);
        });
        world.session().tickEnd();
    }
}
