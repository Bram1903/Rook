/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item;

import ac.rook.protocol.world.item.component.DataComponentType;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class HashedStack {
    public static final HashedStack EMPTY = new HashedStack(true, ItemType.AIR, 0, Map.of(), Set.of(), null);

    private final boolean empty;
    private final ItemType type;
    private final int count;
    private final Map<DataComponentType<?>, Integer> addedComponents;
    private final Set<DataComponentType<?>> removedComponents;
    private final @Nullable ItemStack stack;

    private HashedStack(
            boolean empty,
            ItemType type,
            int count,
            Map<DataComponentType<?>, Integer> addedComponents,
            Set<DataComponentType<?>> removedComponents,
            @Nullable ItemStack stack) {
        this.empty = empty;
        this.type = Objects.requireNonNull(type);
        this.count = count;
        this.addedComponents = Map.copyOf(addedComponents);
        this.removedComponents = Set.copyOf(removedComponents);
        this.stack = stack;
    }

    public static HashedStack of(ItemType type, int count) {
        return new HashedStack(false, type, count, Map.of(), Set.of(), null);
    }

    public static HashedStack of(ItemStack stack) {
        return new HashedStack(
                stack.isEmpty(), stack.type(), stack.isEmpty() ? 0 : stack.count(), Map.of(), Set.of(), stack);
    }

    public boolean isEmpty() {
        return empty;
    }

    public ItemType type() {
        return type;
    }

    public int count() {
        return count;
    }

    public @Nullable ItemStack stack() {
        return stack;
    }

    public Map<DataComponentType<?>, Integer> addedComponents() {
        return addedComponents;
    }

    public Set<DataComponentType<?>> removedComponents() {
        return removedComponents;
    }

    public HashedStack withAddedComponents(Map<DataComponentType<?>, Integer> addedComponents) {
        return new HashedStack(false, type, count, addedComponents, removedComponents, null);
    }

    public HashedStack withRemovedComponents(Set<DataComponentType<?>> removedComponents) {
        return new HashedStack(false, type, count, addedComponents, removedComponents, null);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof HashedStack hashed
                && hashed.empty == empty
                && hashed.count == count
                && hashed.type.equals(type)
                && hashed.addedComponents.equals(addedComponents)
                && hashed.removedComponents.equals(removedComponents)
                && Objects.equals(hashed.stack, stack);
    }

    @Override
    public int hashCode() {
        return Objects.hash(empty, type, count, addedComponents, removedComponents, stack);
    }

    @Override
    public String toString() {
        if (stack != null) {
            return stack.toString();
        }
        return empty
                ? "<empty>"
                : count + " " + type.identifier() + " " + addedComponents + " without " + removedComponents;
    }
}
