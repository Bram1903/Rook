/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.effects;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsableItems;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockChangedAck;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

// SuspiciousStewEffects.onConsume, the one consumed item whose effects the client adds by itself
public final class StewTracker {

    private final RookPlayer player;
    private final Transactions transactions;
    private final UsingItem usingItem;
    private final Effects effects;
    private final List<UnacknowledgedUse> unacknowledged = new ArrayList<>();

    public StewTracker(RookPlayer player) {
        this.player = player;
        this.transactions = player.transactions();
        this.usingItem = player.inventory().usingItem();
        this.effects = player.effects();
    }

    // Consumable.startConsuming, which finishes an item of no ticks in the use itself, ahead of the server. The server
    // handles and acknowledges only the uses of a client that has loaded
    public void useItem(UseItem packet) {
        EatenStew stew = new EatenStew();
        SlotContents hand = usingItem.stacks(packet.hand());
        for (int index = 0; index < hand.possibleCount(); index++) {
            ItemStack stack = hand.possible(index);
            if (UsableItems.consumedInstantly(stack)) {
                stew.add(stack);
            }
        }
        if (!stew.isEmpty() && player.clientLoad().loaded().isTrue()) {
            effects.eat(stew);
            unacknowledged.add(new UnacknowledgedUse(packet.sequence(), stew));
        }
    }

    // ServerGamePacketListenerImpl.tick acknowledges the uses it has handled, behind what they sent
    public void blockChangedAck(BlockChangedAck packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        int sequence = packet.sequence();
        unacknowledged.removeIf(use -> {
            boolean handled = use.sequence() <= sequence;
            if (handled) {
                endAtPostPing(use.stew());
            }
            return handled;
        });
    }

    // Player.handleEntityEvent: LivingEntity.updateUsingItem counts on the client too, but only this event finishes the
    // use there, and the server sends it right ahead of the effects
    public void entityEvent(EntityEvent packet, AfterContext context) {
        boolean completes = EntityEvent.Type.USE_ITEM_COMPLETE.equals(packet.event());
        if (!completes || !player.isOwn(packet.entityId(), context)) {
            return;
        }
        EatenStew stew = new EatenStew();
        transactions.queueToPrePing(() -> {
            addInUse(stew);
            effects.eat(stew);
        });
        endAtPostPing(stew);
    }

    public void newPlayer(AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        for (UnacknowledgedUse use : unacknowledged) {
            endAtPostPing(use.stew());
        }
        unacknowledged.clear();
    }

    private void addInUse(EatenStew stew) {
        for (int index = 0; index < usingItem.possibleCount(); index++) {
            SlotContents hand = usingItem.handInUse(index);
            if (hand != null) {
                stew.add(hand);
            }
        }
    }

    private void endAtPostPing(EatenStew stew) {
        transactions.queueToPostPing(() -> effects.endStew(stew));
    }

    private record UnacknowledgedUse(int sequence, EatenStew stew) {}
}
