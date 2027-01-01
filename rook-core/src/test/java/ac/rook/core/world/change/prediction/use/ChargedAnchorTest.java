/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.world.WorldSession;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.ghost.GhostOutcome;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// RespawnAnchorBlock.charge, which the client runs itself, so the anchor stays until the ack of the last charge
class ChargedAnchorTest {

    private static final int HOTBAR = 36;
    private static final BlockPosition ANCHOR = new BlockPosition(5, 64, 5);

    private final WorldSession world = new WorldSession(Release.V1_21_11);
    private int sequence;

    @Test
    void theAnchorStaysUntilTheLastChargeIsAcked() {
        clickTwice(ItemType.GLOWSTONE, 0);
        assertThat(mayBeAnchor()).isTrue();

        ack(2);
        assertThat(mayBeAnchor()).isFalse();
    }

    @Test
    void aCancelledAnchorStaysUntilItsChargeIsAcked() {
        world.confirmed(() -> world.groundChunk(0, 0));
        setSlot(0, ItemType.RESPAWN_ANCHOR);
        setSlot(1, ItemType.GLOWSTONE);
        world.standAt(7.5, 64.0, 5.5);
        look();
        click(new BlockPosition(ANCHOR.x(), ANCHOR.y() - 1, ANCHOR.z()), Direction.UP, new Vector3f(0.9F, 1.0F, 0.5F));
        world.world().predictions().end(sequence, GhostOutcome.DENIED);
        world.session().send(Play.Serverbound.SET_CARRIED_ITEM, select -> select.slot(1));
        click();

        ack(1);
        assertThat(mayBeAnchor()).isTrue();

        ack(2);
        assertThat(mayBeAnchor()).isFalse();
    }

    @Test
    void anotherItemDoesNotKeepIt() {
        clickTwice(ItemType.STICK, 0);

        assertThat(mayBeAnchor()).isFalse();
    }

    @Test
    void aFullAnchorTakesNoMoreCharges() {
        clickTwice(ItemType.GLOWSTONE, 3);

        assertThat(mayBeAnchor()).isFalse();
    }

    @Test
    void aBlockIsPlacedOnlyAgainstAnEmptyAnchor() {
        clickOnce(ItemType.STONE, 1);
        assertThat(nothingBesideIt()).isTrue();

        clickOnce(ItemType.STONE, 0);
        assertThat(nothingBesideIt()).isFalse();
    }

    private void clickTwice(ItemType item, int charges) {
        clickOnce(item, charges);
        world.confirmed(() -> world.block(ANCHOR.x(), ANCHOR.y(), ANCHOR.z(), BlockType.AIR));
        click();
        ack(1);
    }

    private void clickOnce(ItemType item, int charges) {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.BLOCK_UPDATE, update -> {
                update.position(ANCHOR);
                update.blockState(world.chunks().state(BlockType.RESPAWN_ANCHOR).with(BlockProperty.CHARGES, charges));
            });
        });
        setSlot(0, item);
        world.standAt(7.5, 64.0, 5.5);
        look();
        click();
    }

    private void setSlot(int slot, ItemType item) {
        world.confirmed(() ->
                world.setSlot(0, HOTBAR + slot, world.player().user().data().itemStack(item, 64)));
    }

    private void click() {
        click(ANCHOR, Direction.EAST, new Vector3f(1.0F, 0.12F, 0.5F));
    }

    private void click(BlockPosition clicked, Direction face, Vector3f at) {
        int sent = ++sequence;
        world.session().send(Play.Serverbound.USE_ITEM_ON, use -> {
            use.hand(InteractionHand.MAIN_HAND);
            use.hitResult(BlockHitResult.of(clicked, face, at));
            use.sequence(sent);
        });
        world.session().swing(Release.V1_21_11);
        look();
    }

    private void look() {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(7.5, 64.0, 5.5));
            move.rotation(new Rotation(90.0F, 45.0F));
            move.onGround(true);
        });
        world.session().tickEnd();
    }

    private void ack(int sequence) {
        world.confirmed(() ->
                world.session().sendToClient(Play.Clientbound.BLOCK_CHANGED_ACK, packet -> packet.sequence(sequence)));
    }

    private boolean nothingBesideIt() {
        return world.world()
                .block(ANCHOR.x() + 1, ANCHOR.y(), ANCHOR.z())
                .matches(BlockState::isAir)
                .isTrue();
    }

    private boolean mayBeAnchor() {
        PossibleBlock block = world.world().block(ANCHOR.x(), ANCHOR.y(), ANCHOR.z());
        return block instanceof PossibleBlock.Unknown(List<BlockSummary> oneOf)
                && oneOf != null
                && oneOf.stream().anyMatch(possible -> BlockType.RESPAWN_ANCHOR.equals(possible.type()));
    }
}
