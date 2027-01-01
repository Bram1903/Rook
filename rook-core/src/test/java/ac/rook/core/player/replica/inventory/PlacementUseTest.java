/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.state.TriState;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlacementUseTest {

    private static final BlockHitResult BLOCK =
            BlockHitResult.of(new BlockPosition(0, 63, 2), Direction.UP, new Vector3f(0.5F, 1.0F, 0.5F));

    private final InventorySession session = new InventorySession(Release.V1_21_11);

    @BeforeEach
    void sendTheBlock() {
        session.receive(session.serverTick(() -> new WorldSession(session.session()).groundChunk(0, 0)));
    }

    @Test
    void aCrystalIsOnlyPlacedHoweverManyAreLeft() {
        hold(ItemType.END_CRYSTAL);
        useOnBlock();
        assertThat(session.inventory().selected().predicted()).isTrue();
        useOnBlock();
        assertThat(using()).isEqualTo(TriState.FALSE);
    }

    @Test
    void aBottleMayHoldADrinkOnceItWasUsed() {
        hold(ItemType.GLASS_BOTTLE);
        useOnBlock();
        useOnBlock();
        assertThat(using()).isEqualTo(TriState.UNKNOWN);
    }

    private void hold(ItemType type) {
        session.receive(session.setSlot(0, InventorySession.HOTBAR, session.stack(type, 16)));
    }

    private void useOnBlock() {
        session.send(Play.Serverbound.USE_ITEM_ON, (UseItemOn packet) -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.hitResult(BLOCK);
        });
    }

    private TriState using() {
        return session.inventory().usingItem().using();
    }
}
