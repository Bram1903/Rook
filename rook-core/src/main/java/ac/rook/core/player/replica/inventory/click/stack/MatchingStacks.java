/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click.stack;

import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class MatchingStacks {

    private final HashedStack sent;
    private final List<ItemStack> matching = new ArrayList<>(1);
    private final List<ItemStack> sameType = new ArrayList<>(1);

    MatchingStacks(HashedStack sent) {
        this.sent = sent;
    }

    HashedStack sent() {
        return sent;
    }

    List<ItemStack> matching() {
        return matching;
    }

    List<ItemStack> sameType() {
        return sameType;
    }

    // false where the click names its components only, so a stack that matches may still be another one
    boolean exact() {
        return sent.stack() != null;
    }

    void include(List<ItemStack> stacks) {
        for (int index = 0; index < stacks.size(); index++) {
            include(stacks.get(index));
        }
    }

    private void include(ItemStack stack) {
        if (!stack.type().equals(sent.type())) {
            return;
        }
        ItemStack whole = sent.stack();
        ItemStack known = stack.withCount(sent.count());
        sameType.add(known);
        boolean matches = whole != null ? stack.isSameItemSameComponents(whole) : HashedComponents.same(stack, sent);
        if (matches) {
            matching.add(known);
        }
    }
}
