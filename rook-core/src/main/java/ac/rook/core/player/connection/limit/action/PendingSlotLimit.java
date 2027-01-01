/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.action;

import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.component.DataComponentType;

// ServerGamePacketListenerImpl.handleUseItem uses the item of the slot the server selected, whichever the client has
public final class PendingSlotLimit {

    private final RookPlayer player;

    public PendingSlotLimit(RookPlayer player) {
        this.player = player;
    }

    public boolean cancels(UseItem packet, long nanos) {
        return usesAnotherSlot(packet.hand()) && apply(LimitAction.ITEM_USE, nanos);
    }

    // BlockItem.useOn, which starts to eat where it places nothing
    public boolean cancels(UseItemOn packet, long nanos) {
        return usesAnotherSlot(packet.hand()) && consumesOnServer() && apply(LimitAction.BLOCK_PLACE, nanos);
    }

    private boolean usesAnotherSlot(InteractionHand hand) {
        return InteractionHand.MAIN_HAND.equals(hand)
                && player.inventory().selectedSlot().differsOnServer();
    }

    private boolean consumesOnServer() {
        int slot = player.inventory().selectedSlot().onServer();
        return player.inventory().menu().hotbar(slot).newest().has(DataComponentType.CONSUMABLE);
    }

    private boolean apply(LimitAction action, long nanos) {
        ReachedLimit reached = new ReachedLimit(Limit.SLOT_DESYNC, 0, 0, "");
        return player.limits().apply(reached, action, "the server changed the slot", nanos);
    }
}
