/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import ac.rook.protocol.world.entity.data.field.living.LivingEntityFlag;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class UsingItemTracker {

    private final RookPlayer player;
    private final UsingItem usingItem;
    private final SplitState<ItemUse> use;
    private final UseStart useStart;
    private final PendingClicks pendingClicks;
    // what the client had in a hand as it last used it, none for one of several
    private final Map<InteractionHand, ItemType> lastUsed = new EnumMap<>(InteractionHand.class);
    // the hands last used behind a click the server may yet correct, which hides what it starts to use
    private final Set<InteractionHand> usedBehindClick = EnumSet.noneOf(InteractionHand.class);
    private final Map<InteractionHand, ItemType> written = new EnumMap<>(InteractionHand.class);
    private @Nullable ItemType item; // what the hand held when the server set it in use
    private @Nullable InteractionHand startedHand;
    private @Nullable InteractionHand clickedHand;
    private boolean startedEmpty; // whether the server started a use in this tick for a slot the client has nothing in
    private boolean mayUseOwn; // whether the client may use an item as the start of the server reaches it
    private boolean mayUseOther; // whether a use of its own may keep the client from the one the server started

    public UsingItemTracker(RookPlayer player) {
        this.player = player;
        this.usingItem = player.inventory().usingItem();
        this.use = usingItem.use();
        this.useStart = new UseStart(player);
        this.pendingClicks = new PendingClicks(player);
    }

    public void useItem(UseItem packet) {
        InteractionHand hand = packet.hand();
        SlotContents stacks = usingItem.stacks(hand);
        usingItem.used(hand);
        ItemType type = stacks.type();
        if (type != null) {
            lastUsed.put(hand, type);
        } else {
            lastUsed.remove(hand);
        }
        boolean mayStart = UsableItems.mayStartUsing(stacks);
        if (mayStart) {
            usingItem.usedOnServer(true);
        }
        used(hand);
        if (usingItem.certainlyUsing()) {
            usingItem.usedAgain(true);
            return;
        }
        if (useStart.certain(stacks)) {
            startedHand = hand;
        }
        use.setByClient(mayStart ? ItemUse.mayBeUsing(hand) : ItemUse.NONE);
    }

    public void useItemOn(UseItemOn packet) {
        InteractionHand hand = packet.hand();
        used(hand);
        if (!usingItem.certainlyUsing() && UsableItems.mayUseOnBlock(usingItem.stacks(hand))) {
            use.setByClient(ItemUse.mayBeUsing(hand));
        }
    }

    private void used(InteractionHand hand) {
        if (pendingClicks.any() || player.packetCancels().inventoryResync().missing()) {
            usedBehindClick.add(hand);
        } else {
            usedBehindClick.remove(hand);
        }
    }

    // ServerPlayer.tick closes a menu out of reach, and the clicks of that tick were left alone
    public void menuClosed() {
        if (pendingClicks.mayBeUnhandled()) {
            player.packetCancels().inventoryResync().request();
        }
    }

    public long pendingClicks() {
        return pendingClicks.any() ? pendingClicks.clicks() : 0;
    }

    public void serverTickEnd() {
        pendingClicks.serverTickEnd();
    }

    public void releaseUseItem() {
        usingItem.released();
        usingItem.endedOnServer();
        clickedHand = null;
        startedHand = null;
        use.setByClient(ItemUse.NONE);
    }

    // ServerGamePacketListenerImpl.handleSetCarriedItem ends the use for another slot than the server has, and
    // LivingEntity.updatingUsingItem for another item in the hand
    public void setCarriedItem(boolean anotherSlot) {
        if (!anotherSlot && !mayHoldAnother(InteractionHand.MAIN_HAND)) {
            return;
        }
        startedHand = null;
        if (anotherSlot && !mayUseOffHand()) {
            usingItem.endedOnServer();
        }
        if (startedEmpty) {
            use.setByClient(ItemUse.mayBeUsing(InteractionHand.MAIN_HAND));
            return;
        }
        // a slot key pressed in the last tick is sent only now, so the server may have started a use of this slot's
        // item
        if ((usingItem.usedAgain() || usingItem.using().canBeTrue()) && !mayUseOffHand()) {
            use.setByClient(ItemUse.mayBeUsing(InteractionHand.MAIN_HAND));
        }
    }

    // LivingEntity.updatingUsingItem: a drop ends the use only where it leaves the hand in use empty
    public void drop(boolean all) {
        startedHand = null;
        boolean mayEmpty = all || usingItem.stacks(InteractionHand.MAIN_HAND).minCount() <= 1;
        if (mayEmpty && usingItem.using().canBeTrue() && !certainlyUsesOffHand()) {
            use.setByClient(ItemUse.mayBeUsing(InteractionHand.MAIN_HAND));
            usingItem.mayHaveEnded(true);
        }
    }

    public void written() {
        ItemUse newest = use.newest();
        if (newest.using().isTrue()
                && !usingItem.stacks(newest.hand()).newest().type().equals(item)) {
            use.set(ItemUse.mayBeUsing(newest.hand()));
        }
        endWithItem(InteractionHand.MAIN_HAND);
        endWithItem(InteractionHand.OFF_HAND);
    }

    // LivingEntity.updatingUsingItem for a use the client started itself with this write on its way
    private void endWithItem(InteractionHand hand) {
        ItemType type = usingItem.stacks(hand).newest().type();
        if (type.equals(written.put(hand, type))) {
            return;
        }
        player.queueToPrePing(() -> {
            ItemUse own = use.confirmed();
            if (own.using().isTrue() && hand.equals(own.hand()) && mayHoldAnother(hand)) {
                use.setByClient(ItemUse.mayBeUsing(hand));
            }
        });
    }

    // a click may take the item away and the next one put it back before LivingEntity.updatingUsingItem compares them
    public void clicked() {
        pendingClicks.clicked();
        startedHand = null;
        clickedHand = null;
        for (int index = 0; index < use.possibleCount(); index++) {
            ItemUse possible = use.possible(index);
            if (possible.using().isTrue() && mayHoldAnother(possible.hand())) {
                clickedHand = possible.hand();
            }
        }
    }

    // LivingEntity.updatingUsingItem, once a tick behind the clicks and ahead of the move. The clicks that still
    // waited as the use started are used in that tick, and no other until it ends
    public void updateUsingItem() {
        if (startedHand != null && useStart.certain(usingItem.stacks(startedHand))) {
            item = usingItem.stacks(startedHand).newest().type();
            use.setByClient(ItemUse.using(startedHand));
            usingItem.started();
        }
        startedHand = null;
        if (clickedHand != null) {
            use.setByClient(ItemUse.mayBeUsing(clickedHand));
            usingItem.mayHaveEnded(true);
            clickedHand = null;
        }
    }

    public void tickEnd() {
        startedEmpty = false;
        usingItem.tickEnd();
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        if (!player.isOwn(packet.entityId(), context)) {
            return;
        }
        Set<LivingEntityFlag> flags = packet.entityData(EntityType.PLAYER).get(LivingEntity.LIVING_ENTITY_FLAGS);
        if (flags == null) {
            return;
        }
        if (!flags.contains(LivingEntityFlag.IS_USING)) {
            usingItem.flagSent(false);
            player.queueToPrePing(usingItem::endMayArrive);
            player.queueToPostPing(usingItem::endReceived);
            use.set(ItemUse.NONE);
            return;
        }
        InteractionHand hand =
                flags.contains(LivingEntityFlag.OFF_HAND) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        item = usingItem.stacks(hand).newest().type();
        usingItem.flagSent(true);
        boolean slows = UsableItems.slows(usingItem.stacks(hand).newest());
        if (slows) {
            usingItem.slowedBy(hand);
        }
        if (usedBehindClick.contains(hand)) {
            usingItem.usedOnServer(true);
            usingItem.slowedOnServer(slows);
        }
        player.queueToPostPing(usingItem::startReceived);
        boolean mayStopItself = UsableItems.mayBeBrush(usingItem.stacks(hand));
        startUsingItem(hand, mayStopItself ? ItemUse.mayBeUsing(hand) : ItemUse.using(hand), slows);
        startDuringOwnUse(hand, item);
    }

    // LocalPlayer.startUsingItem, which starts nothing in an empty hand or beside a use of the client's own. The client
    // may change its hand between the pings
    private void startUsingItem(InteractionHand hand, ItemUse started, boolean slows) {
        SlotContents stacks = usingItem.stacks(hand);
        int ends = usingItem.endsOnServer();
        player.queueToPrePing(() -> {
            mayUseOwn = usingItem.using().canBeTrue();
            mayUseOther = mayUseOther(hand);
            startedEmpty =
                    InteractionHand.MAIN_HAND.equals(hand) && stacks.isEmpty().isTrue();
        });
        player.queueToPostPing(() -> mayUseOther |= mayUseOther(hand));
        use.setIf(() -> !stacks.isEmpty().isTrue() && !certainlyUsesOther(hand), started);
        player.queueToPostPing(() -> {
            boolean ignored = use.confirmed() != started;
            TriState empty = stacks.isEmpty();
            usingItem.usedAgain(usingItem.usedAgain() || InteractionHand.MAIN_HAND.equals(hand));
            usingItem.flagReceived(ends);
            usingItem.mayUseRangeOf(hand);
            boolean another = mayUseOther
                    || InteractionHand.MAIN_HAND.equals(hand)
                            && player.inventory().selectedSlot().mayHaveSelectedAnother();
            if (!certainlyUsesOther(hand) && (empty.isUnknown() || another || ignored && empty.isFalse())) {
                use.setByClient(ItemUse.mayBeUsing(hand));
            }
            if (mayUseOther) {
                use.mayBeSetByClient(ItemUse.mayBeUsingOther(hand));
                usingItem.slowedOnServer(usingItem.slowedOnServer() || slows);
            }
        });
    }

    private boolean mayUseOther(InteractionHand hand) {
        return use.any((other, possible) -> possible.using().canBeTrue() && !other.equals(possible.hand()), hand);
    }

    private boolean certainlyUsesOther(InteractionHand hand) {
        ItemUse own = use.confirmed();
        return own.using().isTrue() && !hand.equals(own.hand());
    }

    // after a swap the client may use what it no longer holds once the server's hands arrive, which ends that use
    private void startDuringOwnUse(InteractionHand hand, ItemType startedByServer) {
        player.queueToPrePing(() -> {
            boolean mayBeAnother = !startedByServer.equals(lastUsed.get(hand));
            if (mayBeAnother && mayUseOwn) {
                use.mayBeSetByClient(ItemUse.mayBeUsing(hand));
            }
        });
    }

    public boolean completes(EntityEvent packet, AfterContext context) {
        return player.isOwn(packet.entityId(), context) && EntityEvent.Type.USE_ITEM_COMPLETE.equals(packet.event());
    }

    public void completeUsingItem() {
        usingItem.endedOnServer();
        use.set(ItemUse.NONE);
    }

    public void newPlayer() {
        startedHand = null;
        use.set(ItemUse.NONE);
    }

    private boolean mayHoldAnother(InteractionHand hand) {
        return !usingItem.stacks(hand).all((expected, stack) -> stack.type().equals(expected), item);
    }

    private boolean certainlyUsesOffHand() {
        return use.all(ItemUse::inOffHand);
    }

    private boolean mayUseOffHand() {
        return use.any(ItemUse::inOffHand);
    }
}
