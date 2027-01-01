/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.packed;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class PackedItemList {
    public static final PackedItemList EMPTY = new PackedItemList(List.of(), null);

    private final List<PackedItem> items;
    private final @Nullable UndecodedRest rest;

    public PackedItemList(List<PackedItem> items, @Nullable UndecodedRest rest) {
        this.items = List.copyOf(items);
        this.rest = rest;
    }

    public List<PackedItem> items() {
        return items;
    }

    public @Nullable UndecodedRest rest() {
        return rest;
    }

    // vanilla's client applies the items in order, so of an index sent twice the last one holds
    public @Nullable PackedItem last(int index) {
        for (int position = items.size() - 1; position >= 0; position--) {
            if (items.get(position).index() == index) {
                return items.get(position);
            }
        }
        return null;
    }

    public PackedItemList with(PackedItem item) {
        List<PackedItem> changed = new ArrayList<>(items.size() + 1);
        boolean placed = false;
        for (PackedItem stored : items) {
            if (stored.index() != item.index()) {
                changed.add(stored);
            } else if (!placed) {
                changed.add(item);
                placed = true;
            }
        }
        if (!placed) {
            changed.add(item);
        }
        return new PackedItemList(changed, rest);
    }

    public PackedItemList without(int index) {
        List<PackedItem> changed = new ArrayList<>(items.size());
        for (PackedItem stored : items) {
            if (stored.index() != index) {
                changed.add(stored);
            }
        }
        return changed.size() == items.size() ? this : new PackedItemList(changed, rest);
    }
}
