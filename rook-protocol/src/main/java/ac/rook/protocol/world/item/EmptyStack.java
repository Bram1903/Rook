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
import java.util.List;

final class EmptyStack implements ItemStack, DataComponentPatch {
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof ItemStack stack && stack.isEmpty();
    }

    @Override
    public boolean isSameItemSameComponents(ItemStack other) {
        return other.isEmpty();
    }

    @Override
    public int hashCode() {
        return 0;
    }

    @Override
    public ItemType type() {
        return ItemType.AIR;
    }

    @Override
    public int count() {
        return 0;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }

    @Override
    public <T> @Nullable T get(DataComponentType<T> component) {
        return null;
    }

    @Override
    public boolean has(DataComponentType<?> component) {
        return false;
    }

    @Override
    public Collection<DataComponentType<?>> components() {
        return List.of();
    }

    @Override
    public DataComponentPatch patch() {
        return this;
    }

    @Override
    public Collection<DataComponentType<?>> added() {
        return List.of();
    }

    @Override
    public Collection<DataComponentType<?>> removed() {
        return List.of();
    }

    @Override
    public ItemStack withCount(int count) {
        return this;
    }

    @Override
    public <T> ItemStack with(DataComponentType<T> component, T value) {
        return this;
    }

    @Override
    public String toString() {
        return "0 minecraft:air";
    }
}
