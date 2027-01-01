/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item;

import ac.rook.protocol.world.item.component.DataComponentPatch;
import ac.rook.protocol.world.item.component.DataComponentType;
import org.jspecify.annotations.Nullable;

import java.util.Collection;

public interface ItemStack {
    ItemStack EMPTY = new EmptyStack();

    @Override
    boolean equals(@Nullable Object other);

    boolean isSameItemSameComponents(ItemStack other);

    @Override
    int hashCode();

    ItemType type();

    int count();

    boolean isEmpty();

    <T> @Nullable T get(DataComponentType<T> component);

    boolean has(DataComponentType<?> component);

    Collection<DataComponentType<?>> components();

    DataComponentPatch patch();

    ItemStack withCount(int count);

    <T> ItemStack with(DataComponentType<T> component, T value);
}
