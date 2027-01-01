/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.use;

import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.world.item.ItemType;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// the items the player used since the last tick end. A use on a block is in BlockHits too
@Getter
public final class ItemUses {

    private boolean usedInAir;
    private boolean released;
    private @Nullable ItemType type;

    public void useItem(SlotContents inHand) {
        usedInAir = true;
        useItemOn(inHand);
    }

    public void useItemOn(SlotContents inHand) {
        type = inHand.mayHoldOther() ? null : inHand.type();
    }

    public void releaseUseItem() {
        released = true;
    }

    public void tickEnd() {
        usedInAir = false;
        released = false;
        type = null;
    }
}
