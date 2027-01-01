/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.strength;

import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

// Player.attackStrengthTicker of a player who held each item sent. One who scrolls and presses a slot key within a tick
// may have held another, too rarely to charge a weapon with
final class SentCharge {

    private @Nullable ItemType item;
    private int ticker = AttackStrength.NEVER_RESET;
    private int ticksSinceAttack = AttackStrength.NEVER_RESET;
    private int ticksSinceChange;
    private boolean certain = true;

    void attack() {
        ticker = 0;
        ticksSinceAttack = 0;
    }

    void tickEnd(SlotContents held) {
        ticker = Math.min(ticker + 1, AttackStrength.NEVER_RESET);
        // a slot key is sent a tick after it changed the item, and the item of an attack is certain
        int atFirst = ticksSinceAttack == 1 ? 0 : 1;
        ticksSinceChange = certain ? atFirst : ticksSinceChange + 1;
        ItemType newest = certainItem(held);
        certain = newest != null;
        if (certain) {
            if (item != null && !item.equals(newest)) {
                ticker = Math.min(ticker, ticksSinceChange);
            }
            item = newest;
        }
        ticksSinceAttack = Math.min(ticksSinceAttack + 1, AttackStrength.NEVER_RESET);
    }

    // a use takes from the stack, and the last of it leaves the hand empty
    private static @Nullable ItemType certainItem(SlotContents held) {
        return held.mayHoldOther() || held.isEmpty().isUnknown() ? null : held.type();
    }

    float charge(float delay) {
        return ticker / delay;
    }
}
