/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack;

import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.stack.patch.AddedEntry;
import ac.rook.protocol.world.item.stack.patch.EncodedValue;
import ac.rook.protocol.world.item.stack.patch.PatchEntry;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

public final class StackEquality {
    // vanilla's stacks match where both are empty, whatever count or item each holds
    public boolean equal(ItemStack stack, @Nullable Object other) {
        if (!(other instanceof ItemStack that)) {
            return false;
        }
        if (stack.isEmpty() || that.isEmpty()) {
            return stack.isEmpty() && that.isEmpty();
        }
        return stack.count() == that.count() && sameItemSameComponents(stack, that);
    }

    public boolean sameItemSameComponents(ItemStack stack, ItemStack other) {
        if (stack.isEmpty() || other.isEmpty()) {
            return stack.isEmpty() && other.isEmpty();
        }
        if (!stack.type().equals(other.type())) {
            return false;
        }
        if (stack instanceof ComponentStack left && other instanceof ComponentStack right && sameShape(left, right)) {
            return sameAdded(left, right);
        }
        return sameValues(stack, other);
    }

    private static boolean sameValues(ItemStack stack, ItemStack other) {
        Collection<DataComponentType<?>> components = stack.components();
        if (components.size() != other.components().size()) {
            return false;
        }
        for (DataComponentType<?> component : components) {
            if (!Objects.equals(stack.get(component), other.get(component))) {
                return false;
            }
        }
        return true;
    }

    // a nested stack is compared once, or every level it lies in would double the work
    private static boolean sameShape(ComponentStack left, ComponentStack right) {
        if (left.itemId() != right.itemId()
                || !left.protocolComponents().sameValues(right.protocolComponents())
                || left.entries().entries().size() != right.entries().entries().size()) {
            return false;
        }
        List<PatchEntry> entries = left.entries().entries();
        for (int index = 0; index < entries.size(); index++) {
            PatchEntry entry = entries.get(index);
            PatchEntry match = right.entries().find(entry.id());
            if (match == null || entry instanceof AddedEntry != match instanceof AddedEntry) {
                return false;
            }
        }
        return true;
    }

    // short values first: stacks that differ mostly do so in one of them, and a long one takes long to compare
    private static boolean sameAdded(ComponentStack left, ComponentStack right) {
        return sameAdded(left, right, false) && sameAdded(left, right, true);
    }

    private static boolean sameAdded(ComponentStack left, ComponentStack right, boolean isLong) {
        List<PatchEntry> entries = left.entries().entries();
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index) instanceof AddedEntry added
                    && isLong(added) == isLong
                    && !sameValue(added, left, right)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isLong(AddedEntry entry) {
        return entry instanceof EncodedValue value && value.isLong();
    }

    // the same bytes are the same value, and decoding a full bundle takes long
    private static boolean sameValue(AddedEntry entry, ComponentStack left, ComponentStack right) {
        DataComponentType<?> component = entry.component().type();
        if (!(entry instanceof EncodedValue value && right.entries().find(entry.id()) instanceof EncodedValue other)) {
            return Objects.equals(left.get(component), right.get(component));
        }
        if (value.sameBytes(other)) {
            return true;
        }
        if (value.isKnownToDifferFrom(other)) {
            return false;
        }
        boolean same = Objects.equals(left.get(component), right.get(component));
        if (!same) {
            value.foundToDifferFrom(other);
        }
        return same;
    }

    public int hashCode(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        return Objects.hash(stack.type(), stack.count(), values(stack));
    }

    public String toString(ItemStack stack) {
        if (stack.isEmpty()) {
            return "0 minecraft:air";
        }
        StringJoiner patch = new StringJoiner(", ", "{", "}");
        for (DataComponentType<?> component : stack.patch().added()) {
            patch.add(component + "=>" + stack.get(component));
        }
        for (DataComponentType<?> component : stack.patch().removed()) {
            patch.add("!" + component);
        }
        return stack.count() + " " + stack.type().identifier() + " " + patch;
    }

    private static Map<DataComponentType<?>, Object> values(ItemStack stack) {
        Map<DataComponentType<?>, Object> values = new HashMap<>();
        for (DataComponentType<?> component : stack.components()) {
            values.put(component, Objects.requireNonNull(stack.get(component), component::toString));
        }
        return values;
    }
}
