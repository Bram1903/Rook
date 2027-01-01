/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use.stack;

import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.Set;

// the bucket BucketItem.use leaves in the hand, before the server sends it
final class UsedBucket {

    private final GameData data;
    private final AddedStack addedStack;

    UsedBucket(GameData data, AddedStack addedStack) {
        this.data = data;
        this.addedStack = addedStack;
    }

    void use(Slot hand, Set<ItemType> mayLeave) {
        boolean pours = hand.any(UsedBucket::pours);
        boolean fills = hand.any(stack -> stack.type().equals(ItemType.BUCKET));
        for (ItemType left : mayLeave) {
            boolean empties = left.equals(ItemType.BUCKET);
            if (empties ? pours : fills) {
                hand.addPossible(data.itemStack(left, 1));
            }
            if (!empties && fills) {
                addedStack.fillBucket(hand, data.itemStack(left, 1));
            }
        }
    }

    private static boolean pours(ItemStack stack) {
        return stack.type().equals(ItemType.WATER_BUCKET) || stack.type().equals(ItemType.LAVA_BUCKET);
    }
}
