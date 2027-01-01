/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.strength;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

// Player.attackStrengthTicker as two numbers, one never below the client's and one never above it
public final class AttackStrength {

    static final int NEVER_RESET = 1 << 20;
    private static final int TICKS_TO_CONFIRM = 2;

    private final SentCharge sent = new SentCharge();
    private final List<ItemType> confirmedItems = new ArrayList<>(2);
    private final List<ItemType> previousItems = new ArrayList<>(2);
    private int ticker = NEVER_RESET;
    private int minTicker;
    private int sinceConfirmed;
    private int ticksInRow;
    private boolean anotherItem;
    private boolean mayHaveHeldAnother;
    private long previousChanges = -1;

    // Player.cannotAttackWithItem at the last attack
    @Getter
    private boolean chargedEnough = true;

    @Getter
    private boolean chargedAsSent = true;

    void attack(SlotContents held, double attackSpeed) {
        float delay = (float) (1.0 / attackSpeed * TickRate.TICKS_PER_SECOND);
        float needed = held.predicted() ? 0.0F : minCharge(held);
        chargedEnough = ticker / delay >= needed;
        chargedAsSent = sent.charge(delay) >= needed;
        sent.attack();
        ticker = 0;
        minTicker = 0;
        if (!held.predicted()) {
            // Minecraft.handleKeybinds selects a slot ahead of the attack, so Player.tick sees this item in this tick
            confirmedItems.clear();
            addItems(held, confirmedItems);
            sinceConfirmed = -1;
            ticksInRow = 0;
        }
    }

    void tickEnd(SlotContents held, boolean slotSent) {
        sent.tickEnd(held);
        ticker = Math.min(ticker + 1, NEVER_RESET);
        sinceConfirmed++;
        if (sinceConfirmed > 0) {
            confirmPreviousItem(slotSent);
        }
        minTicker = keptItem(held) ? Math.min(minTicker + 1, NEVER_RESET) : 0;
        mayHaveHeldAnother = false;
        previousChanges = held.changes();
        previousItems.clear();
        if (!held.predicted()) {
            addItems(held, previousItems);
        }
    }

    // Player.tick resets it for another item. MultiPlayerGameMode.tick sends a slot whose key was pressed behind the
    // last packet, unless the player has scrolled back by then, so what one tick held is not certain yet
    private void confirmPreviousItem(boolean slotSent) {
        if (slotSent || previousItems.isEmpty()) {
            ticksInRow = 0;
            return;
        }
        boolean another = !confirmedItems.isEmpty() && !sharesItem();
        ticksInRow = another == anotherItem ? ticksInRow + 1 : 1;
        anotherItem = another;
        if (ticksInRow < TICKS_TO_CONFIRM) {
            return;
        }
        if (another) {
            ticker = Math.min(ticker, sinceConfirmed - 1);
        }
        confirmedItems.clear();
        for (int index = 0; index < previousItems.size(); index++) {
            confirmedItems.add(previousItems.get(index));
        }
        sinceConfirmed = TICKS_TO_CONFIRM;
        anotherItem = false;
    }

    private boolean sharesItem() {
        for (int index = 0; index < previousItems.size(); index++) {
            if (confirmedItems.contains(previousItems.get(index))) {
                return true;
            }
        }
        return false;
    }

    private static void addItems(SlotContents held, List<ItemType> items) {
        for (int index = 0; index < held.possibleCount(); index++) {
            items.add(held.possible(index).type());
        }
    }

    // MultiPlayerGameMode.tick sends a slot selected in the tick before, where Player.tick reset it for that item
    void setCarriedItem(SlotContents held) {
        mayHaveHeldAnother |= !sameItem(held);
    }

    private boolean keptItem(SlotContents held) {
        return !mayHaveHeldAnother && sameItem(held);
    }

    // Player.tick resets it for another item alone, also where the slot is another
    private boolean sameItem(SlotContents held) {
        return unchanged(held) || sameType(held);
    }

    private boolean unchanged(SlotContents held) {
        return held.newestConfirmed() && held.changes() == previousChanges;
    }

    private boolean sameType(SlotContents held) {
        return !held.predicted()
                && held.possibleCount() == 1
                && previousItems.size() == 1
                && previousItems.getFirst().equals(held.possible(0).type());
    }

    // a missed swing and a stopped dig reset it too, and no packet shows it
    void mayHaveReset() {
        minTicker = 0;
    }

    // its first Player.tick finds Player.lastItemInMainHand empty
    void newPlayer() {
        mayHaveReset();
        mayHaveHeldAnother = true;
    }

    // Player.attack
    boolean charged(SlotContents held, double minAttackSpeed) {
        return keptItem(held) && charged(minTicker, minAttackSpeed);
    }

    boolean mayBeCharged(double maxAttackSpeed) {
        return charged(ticker, maxAttackSpeed);
    }

    private static boolean charged(int ticker, double attackSpeed) {
        float delay = (float) (1.0 / attackSpeed * TickRate.TICKS_PER_SECOND);
        return (ticker + 0.5F) / delay > 0.9F;
    }

    private static float minCharge(SlotContents held) {
        float min = Float.MAX_VALUE;
        for (int index = 0; index < held.possibleCount(); index++) {
            Float charge = held.possible(index).get(DataComponentType.MINIMUM_ATTACK_CHARGE);
            min = Math.min(min, charge == null ? 0.0F : charge);
        }
        return min;
    }
}
