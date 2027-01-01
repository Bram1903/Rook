/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.selection;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import lombok.Getter;

public final class SelectedSlot {

    private static final int CHANGES_PER_TICK = 2; // MultiPlayerGameMode.tick and ensureHasSentCarriedItem

    @Getter
    private final SplitState<Integer> state;

    private final SplitState<Integer> sent;

    private int pickSlots = 1; // Minecraft.tick picks ahead of the keys that select another and click

    @Getter
    private int onServer;

    private boolean ensuredSent; // whether the client used or hit something in this tick

    @Getter
    private boolean changed;

    @Getter
    private TriState repeated = TriState.FALSE;

    @Getter
    private int changesThisTick;

    private boolean sentLastTick;

    @Getter
    private long sentCount;

    public SelectedSlot(Transactions transactions) {
        this.state = transactions.splitState(0);
        this.sent = transactions.splitState(0);
    }

    // Inventory.selected
    public boolean maySelect(int slot) {
        return has(selectable(), slot);
    }

    public boolean mayPickWith(int slot) {
        return has(pickSlots, slot);
    }

    public int clickSlots() {
        return pickSlots | slots();
    }

    public int newest() {
        return state.newest();
    }

    public int slots() {
        return ensuredSent ? 1 << sent.confirmed() : selectable();
    }

    public boolean sentThisTick() {
        return changesThisTick > 0;
    }

    // a slot key pressed behind the packet of the last tick selected another, unless a packet says so in this one
    public boolean mayHaveSelectedAnother() {
        return sentLastTick || sentThisTick();
    }

    public boolean overLimit() {
        return changesThisTick > CHANGES_PER_TICK;
    }

    public boolean differsOnServer() {
        return sent.certain() && sent.confirmed() != onServer;
    }

    public void select(int slot) {
        onServer = slot;
        state.set(slot);
    }

    public void login() {
        sent.set(0);
    }

    public void sent(int slot) {
        repeated = sent.is(slot);
        changesThisTick++;
        sentCount++;
        // ServerGamePacketListenerImpl.handleSetCarriedItem ignores any other
        if (InventoryIndex.isHotbarSlot(slot)) {
            sent.setByClient(slot);
        }
    }

    public void selectByClient(int slot) {
        changed = state.is(slot).isFalse();
        onServer = slot;
        pickSlots |= 1 << slot;
        state.setByClient(slot);
    }

    // MultiPlayerGameMode.ensureHasSentCarriedItem sends a slot other than the last sent ahead of a use or a hit, and
    // the client takes no write of the server within a tick
    public void ensureSent() {
        ensuredSent = applySent();
    }

    // MultiPlayerGameMode.tick does the same in every tick
    public void tickEnd() {
        sentLastTick = sentThisTick();
        changesThisTick = 0;
        ensuredSent = false;
        applySent();
        pickSlots = selectable();
    }

    private boolean applySent() {
        if (!sent.certain()) {
            return false;
        }
        int slot = sent.confirmed();
        if (!state.is(slot).isTrue()) {
            state.setByClient(slot);
        }
        return true;
    }

    private int selectable() {
        int slots = 0;
        for (int index = 0; index < state.possibleCount(); index++) {
            slots |= 1 << state.possible(index);
        }
        return slots;
    }

    private static boolean has(int slots, int slot) {
        return (slots & 1 << slot) != 0;
    }
}
