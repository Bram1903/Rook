/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack;

import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentPatch;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.component.ResolvedComponent;
import ac.rook.protocol.world.item.stack.patch.AddedEntry;
import ac.rook.protocol.world.item.stack.patch.Removal;
import ac.rook.protocol.world.item.stack.patch.SetValue;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ComponentStack implements ItemStack {
    private static final StackEquality EQUALITY = new StackEquality();

    private final ProtocolComponents components;
    private final ItemType type;
    private final int itemId;
    private final int count;
    private final PatchEntries patch;

    public ComponentStack(ProtocolComponents components, ItemType type, int itemId, int count, PatchEntries patch) {
        this.components = components;
        this.type = type;
        this.itemId = itemId;
        this.count = count;
        this.patch = patch;
    }

    public ProtocolComponents protocolComponents() {
        return components;
    }

    public int itemId() {
        return itemId;
    }

    public PatchEntries entries() {
        return patch;
    }

    @Override
    public ItemType type() {
        return type;
    }

    @Override
    public int count() {
        return count;
    }

    @Override
    public boolean isEmpty() {
        return count <= 0 || type.equals(ItemType.AIR);
    }

    @Override
    public <T> @Nullable T get(DataComponentType<T> component) {
        ResolvedComponent<T> resolved = components.of(component);
        if (resolved == null || isEmpty()) {
            return null;
        }
        return switch (patch.find(resolved.id())) {
            case null -> components.defaultOf(itemId, resolved);
            case Removal removal -> null;
            case AddedEntry added -> resolved.valueOf(added.component(), added.value());
        };
    }

    @Override
    public boolean has(DataComponentType<?> component) {
        ResolvedComponent<?> resolved = components.of(component);
        if (resolved == null || isEmpty()) {
            return false;
        }
        return switch (patch.find(resolved.id())) {
            case null -> components.hasDefault(itemId, resolved);
            case Removal removal -> false;
            case AddedEntry added -> true;
        };
    }

    @Override
    public Collection<DataComponentType<?>> components() {
        if (isEmpty()) {
            return List.of();
        }
        Set<DataComponentType<?>> present = new LinkedHashSet<>();
        for (ResolvedComponent<?> component : components.defaults(itemId)) {
            if (patch.find(component.id()) == null) {
                present.add(component.type());
            }
        }
        present.addAll(patch().added());
        return List.copyOf(present);
    }

    @Override
    public DataComponentPatch patch() {
        return patch.patch();
    }

    @Override
    public ItemStack withCount(int count) {
        return isEmpty() ? this : new ComponentStack(components, type, itemId, count, patch);
    }

    @Override
    public <T> ItemStack with(DataComponentType<T> component, T value) {
        ResolvedComponent<T> resolved = components.of(component);
        if (resolved == null) {
            throw new IllegalArgumentException("Unknown component " + component + " in this release");
        }
        if (isEmpty()) {
            return this;
        }
        // PatchedDataComponentMap.set
        boolean isDefault = value.equals(components.defaultOf(itemId, resolved));
        return withPatch(isDefault ? patch.without(resolved.id()) : patch.with(new SetValue(resolved, value)));
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return EQUALITY.equal(this, other);
    }

    @Override
    public boolean isSameItemSameComponents(ItemStack other) {
        return EQUALITY.sameItemSameComponents(this, other);
    }

    @Override
    public int hashCode() {
        return EQUALITY.hashCode(this);
    }

    @Override
    public String toString() {
        return EQUALITY.toString(this);
    }

    private ComponentStack withPatch(PatchEntries changed) {
        return new ComponentStack(components, type, itemId, count, changed);
    }
}
