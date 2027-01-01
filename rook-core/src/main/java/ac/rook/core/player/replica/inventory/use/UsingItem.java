/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.PossibleValues;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.combat.AttackRange;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

public final class UsingItem implements PossibleValues<ItemUse> {

    // Minecraft.rightClickDelay: a held key uses again after it, so the server starts that use as soon behind an end
    private static final int USE_AGAIN_TICKS = 4;

    @Getter(AccessLevel.PACKAGE)
    private final SplitState<ItemUse> use;

    private final SlotContents mainHand;
    private final SlotContents offHand;

    @Getter
    private TriState usedHandEmpty = TriState.FALSE;

    @Getter
    private boolean releasedUnused;

    @Getter
    private @Nullable AttackRange usedRange;

    @Getter
    @Setter
    private boolean mayHaveReleased;

    // the server started a use or may have for the client's packet, and the client sent nothing that ends it there
    @Getter
    private boolean usedOnServer;

    // the same for certain, by what the client has in its hand or by the server's flag
    @Getter
    private boolean startedOnServer;

    // whether what the server uses slows the player where a click it may yet correct or the other hand hides it
    @Getter
    private boolean slowedOnServer;

    private @Nullable InteractionHand slowingHand; // the hand of the server's use, where that slows the player

    private boolean flagSent; // whether the newest flag the server sent is of a use

    @Getter(AccessLevel.PACKAGE)
    private int endsOnServer;

    @Getter
    @Setter
    private boolean usedOnServerOnly;

    @Getter
    private boolean startedThisTick; // certainly, by a packet of the client

    // the client sent a use in this tick, or the server started one of the main hand
    @Getter
    private boolean usedAgain;

    private boolean releasedUse;
    private int serverEndTicks; // that the client may still wait for the start behind an end
    private boolean usedBeforeEnd; // whether the client used an item while an end was on its way

    // a click or a drop may have ended the use on the client, where the server goes on with it
    @Getter
    private boolean mayHaveEnded;

    public UsingItem(Transactions transactions, SlotContents mainHand, SlotContents offHand) {
        this.use = transactions.splitState(ItemUse.NONE);
        this.mainHand = mainHand;
        this.offHand = offHand;
    }

    public TriState using() {
        return use.common(ItemUse::using);
    }

    @Override
    public int possibleCount() {
        return use.possibleCount();
    }

    @Override
    public ItemUse possible(int index) {
        return use.possible(index);
    }

    public SlotContents stacks(InteractionHand hand) {
        return InteractionHand.OFF_HAND.equals(hand) ? offHand : mainHand;
    }

    public @Nullable SlotContents handInUse(int index) {
        ItemUse possible = use.possible(index);
        return possible.hand() == null || possible.using().isFalse() ? null : stacks(possible.hand());
    }

    public boolean mayUse(InteractionHand hand) {
        return any(
                (expected, possible) ->
                        expected.equals(possible.hand()) && possible.using().canBeTrue(),
                hand);
    }

    // BundleItem.onUseTick, which swings for each item it throws
    public boolean mayThrow() {
        for (int index = 0; index < use.possibleCount(); index++) {
            SlotContents stacks = handInUse(index);
            if (stacks != null && stacks.any(stack -> stack.has(DataComponentType.BUNDLE_CONTENTS))) {
                return true;
            }
        }
        return false;
    }

    // LivingEntity.updatingUsingItem stops a use whose hand holds another item
    public boolean certainlyUsing() {
        return all(
                (item, possible) ->
                        possible.using().isTrue() && UsableItems.certainlyStartsUsing(item.stacks(possible.hand())),
                this);
    }

    // LivingEntity.updatingUsingItem, which sends nothing. A use since then started another
    public void endUnsent() {
        use.setByClient(usedAgain ? ItemUse.mayBeUsing(InteractionHand.MAIN_HAND) : ItemUse.NONE);
    }

    // LocalPlayer.raycastHitResult picks with the stack in use, ahead of the release that ends it in the same tick and
    // of LivingEntity.updatingUsingItem for another in the hand
    public boolean mayPickInUse() {
        return releasedUse || using().canBeTrue();
    }

    // LocalPlayer.onSyncedDataUpdated: the end of an earlier use stopped the client's own until its start arrives
    public boolean endedByServer() {
        return serverEndTicks > 0;
    }

    void startReceived() {
        serverEndTicks = 0;
    }

    void endMayArrive() {
        usedBeforeEnd = false;
        if (using().canBeTrue()) {
            serverEndTicks = USE_AGAIN_TICKS;
        }
    }

    void endReceived() {
        if (usedBeforeEnd && using().canBeTrue()) {
            serverEndTicks = USE_AGAIN_TICKS;
        }
    }

    void tickEnd() {
        startedThisTick = false;
        usedAgain = false;
        mayHaveEnded = false;
        releasedUse = false;
        serverEndTicks = Math.max(0, serverEndTicks - 1);
    }

    public void usedOnServer(boolean used) {
        usedOnServer = used;
        startedOnServer = used && (startedOnServer || flagSent);
        slowedOnServer &= used;
    }

    void slowedOnServer(boolean slowed) {
        slowedOnServer = slowed;
    }

    void slowedBy(InteractionHand hand) {
        slowingHand = hand;
    }

    public void endedOnServer() {
        usedOnServer(false);
        slowingHand = null;
        endsOnServer++;
    }

    void flagSent(boolean using) {
        flagSent = using;
        if (!using) {
            endedOnServer();
        }
    }

    // ends is how many uses had ended as the server sent its flag
    void flagReceived(int ends) {
        usedOnServer = true;
        startedOnServer |= ends == endsOnServer;
    }

    void started() {
        startedThisTick = true;
        startedOnServer = usedOnServer;
    }

    void usedAgain(boolean usedAgain) {
        this.usedAgain = usedAgain;
    }

    void mayHaveEnded(boolean mayHaveEnded) {
        this.mayHaveEnded = mayHaveEnded;
    }

    void released() {
        releasedUse = using().canBeTrue();
        releasedUnused = using().isFalse();
    }

    void used(InteractionHand hand) {
        if (slowingHand != null && !slowingHand.equals(hand)) {
            usedOnServer = true;
            slowedOnServer = true;
        }
        serverEndTicks = 0;
        usedBeforeEnd = true;
        usedHandEmpty = stacks(hand).isEmpty();
        usedRange = null;
        mayUseRangeOf(hand);
    }

    void mayUseRangeOf(InteractionHand hand) {
        SlotContents used = stacks(hand);
        for (int index = 0; index < used.possibleCount(); index++) {
            AttackRange range = used.attackRange(index);
            if (range != null) {
                usedRange = range;
            }
        }
    }
}
