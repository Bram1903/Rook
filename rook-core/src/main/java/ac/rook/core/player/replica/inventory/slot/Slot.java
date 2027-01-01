/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.slot;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.world.item.ItemStack;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class Slot implements SlotContents {

    private static final int ALL_ITEMS = 1 << 20;
    private static final int NOT_TRADED = -1;

    private final Transactions transactions;
    private final SplitState<ItemStack> stacks;
    private final List<ItemStack> alternatives = new ArrayList<>(0);

    @Getter
    private ItemStack newest = ItemStack.EMPTY;

    @Getter
    private boolean predicted;

    private boolean mayHoldOther;

    private boolean allTaken;
    private int taken;

    private int predictions;
    private long predictedAt; // the newest write that replaces nothing the client changed itself
    private int trade = NOT_TRADED;

    public Slot(Transactions transactions) {
        this.transactions = transactions;
        this.stacks = transactions.splitState(ItemStack.EMPTY, this::overwritten);
    }

    // a stack the server sent, between the ping before it and the ping after it. Where the client changed the slot
    // itself, it applied its own ItemStack.use before the server's, so the write may be what it has from its sending
    public void set(ItemStack sent) {
        ItemStack stack = sent.equals(newest) ? newest : sent; // one copy of a stack the server sends again
        newest = stack;
        stacks.set(stack);
        if (predicted) {
            addAlternative(stack);
        }
    }

    // a stack the client ignores where applies is false as it reaches it, and a change of applies between the two pings
    // leaves both possible
    public void setIf(BooleanSupplier applies, ItemStack stack) {
        long write = stacks.newestSet() + 1;
        transactions.queueToPostPing(() -> {
            if (!applies.getAsBoolean()) {
                maybeIgnored(stack);
                predictedAt = Math.max(predictedAt, write);
            }
        });
        newest = stack;
        stacks.setIf(applies, stack);
        if (predicted) {
            addAlternative(stack);
        }
    }

    long newestWrite() {
        return stacks.newestSet();
    }

    // what the client sent shows that it had this write
    void confirmByClient(long write) {
        stacks.confirmByClient(write);
    }

    public void setByClient(ItemStack stack) {
        newest = stack;
        stacks.setByClient(stack);
        endPrediction();
        changed();
    }

    // the client holds one of these different stacks, and which one is only known where it is certain
    public void setByClient(List<ItemStack> possible, boolean certain) {
        setByClient(possible.getFirst());
        alternatives.addAll(possible.subList(1, possible.size()));
        predicted = !certain;
    }

    public void predict() {
        allTaken = true;
        changedByClient();
        mayHoldOther = true;
    }

    public void trade() {
        boolean onlyTraded = !predicted || trade == predictions;
        predict();
        if (onlyTraded) {
            trade = predictions;
        }
    }

    public void endTrade() {
        if (trade == predictions) {
            endPrediction();
        }
    }

    public void takeAll() {
        if (!isEmpty().isTrue()) {
            allTaken = true;
            changedByClient();
        }
    }

    public void takeOne() {
        if (!isEmpty().isTrue()) {
            taken++;
            changedByClient();
        }
    }

    public void confirmTaken() {
        ItemStack stack = stacks.possible(0);
        int left = stack.count() - maxTaken();
        setByClient(left > 0 ? stack.withCount(left) : ItemStack.EMPTY);
    }

    // whatever took all of a stack would have left the slot empty
    public void notEmpty() {
        int max = 0;
        for (int index = 0; index < possibleCount(); index++) {
            max = Math.max(max, possible(index).count());
        }
        if (max > 0) {
            allTaken = false;
            taken = Math.min(taken, max - 1);
        }
    }

    public void addPossible(ItemStack stack) {
        allTaken = true;
        changedByClient();
        addAlternative(stack);
    }

    @Override
    public boolean mayHoldOther() {
        return mayHoldOther;
    }

    @Override
    public int possibleCount() {
        return stacks.possibleCount() + alternatives.size();
    }

    @Override
    public ItemStack possible(int index) {
        int written = stacks.possibleCount();
        return index < written ? stacks.possible(index) : alternatives.get(index - written);
    }

    @Override
    public boolean newestConfirmed() {
        return stacks.newestConfirmed();
    }

    @Override
    public long changes() {
        return stacks.changes() + predictions;
    }

    @Override
    public int minCount() {
        int min = Integer.MAX_VALUE;
        for (int index = 0; index < possibleCount(); index++) {
            min = Math.min(min, possible(index).count());
        }
        return min - maxTaken();
    }

    public int maxTaken() {
        return allTaken ? ALL_ITEMS : taken;
    }

    @Override
    public @Nullable ItemStack certain() {
        return predicted || possibleCount() != 1 ? null : stacks.possible(0);
    }

    private void changedByClient() {
        predicted = true;
        changed();
    }

    private void changed() {
        predictions++;
        predictedAt = stacks.newestPossible();
    }

    private void addAlternative(ItemStack stack) {
        if (!alternatives.contains(stack)) {
            alternatives.add(stack);
        }
    }

    private void maybeIgnored(ItemStack stack) {
        if (!stacks.all(ItemStack::equals, stacks.possible(0))) {
            for (int index = 0; index < stacks.possibleCount(); index++) {
                addPossible(stacks.possible(index));
            }
        } else if (newest.equals(stack)) {
            newest = stacks.confirmed();
        }
    }

    // a write the client got after it changed the slot itself replaces what it had
    private void overwritten(long write) {
        if (write > predictedAt) {
            endPrediction();
        }
        if (stacks.newestConfirmed()) {
            newest = stacks.confirmed();
        }
    }

    private void endPrediction() {
        predicted = false;
        mayHoldOther = false;
        allTaken = false;
        taken = 0;
        alternatives.clear();
    }
}
