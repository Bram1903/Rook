/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click.stack;

import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentPatch;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.Collection;
import java.util.Set;

// from 1.21.5 a click has a number for each component, which the library does not compute
public final class HashedComponents {

    private HashedComponents() {}

    public static boolean same(ItemStack stack, HashedStack described) {
        DataComponentPatch patch = stack.patch();
        return same(patch.added(), described.addedComponents().keySet())
                && same(patch.removed(), described.removedComponents());
    }

    private static boolean same(Collection<DataComponentType<?>> stack, Set<DataComponentType<?>> described) {
        return stack.size() == described.size() && described.containsAll(stack);
    }
}
