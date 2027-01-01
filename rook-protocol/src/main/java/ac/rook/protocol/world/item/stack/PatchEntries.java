/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack;

import ac.rook.protocol.world.item.component.DataComponentPatch;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.ResolvedComponent;
import ac.rook.protocol.world.item.stack.patch.AddedEntry;
import ac.rook.protocol.world.item.stack.patch.PatchEntry;
import ac.rook.protocol.world.item.stack.patch.Removal;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class PatchEntries {
    public static final PatchEntries EMPTY = new PatchEntries(List.of());

    private final List<PatchEntry> entries;
    private @Nullable DataComponentPatch patch;

    private PatchEntries(List<PatchEntry> entries) {
        this.entries = List.copyOf(entries);
    }

    // vanilla keeps a patch as a map, so an entry of a component sent again replaces the first
    public static PatchEntries of(List<PatchEntry> sent) {
        List<PatchEntry> stored = new ArrayList<>(sent.size());
        for (PatchEntry entry : sent) {
            remove(stored, entry.id());
            stored.add(entry);
        }
        return new PatchEntries(stored);
    }

    private static void remove(List<PatchEntry> entries, int id) {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).id() == id) {
                entries.remove(index);
                return;
            }
        }
    }

    public List<PatchEntry> entries() {
        return entries;
    }

    public @Nullable PatchEntry find(int id) {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).id() == id) {
                return entries.get(index);
            }
        }
        return null;
    }

    public PatchEntries with(PatchEntry entry) {
        List<PatchEntry> changed = new ArrayList<>(entries);
        changed.add(entry);
        return of(changed);
    }

    public PatchEntries without(int id) {
        List<PatchEntry> changed = new ArrayList<>(entries);
        remove(changed, id);
        return new PatchEntries(changed);
    }

    DataComponentPatch patch() {
        DataComponentPatch made = patch;
        if (made == null) {
            made = makePatch();
            patch = made;
        }
        return made;
    }

    private DataComponentPatch makePatch() {
        List<DataComponentType<?>> added = new ArrayList<>();
        List<DataComponentType<?>> removed = new ArrayList<>();
        for (PatchEntry entry : entries) {
            switch (entry) {
                case AddedEntry value -> added.add(value.component().type());
                case Removal(int id, ResolvedComponent<?> component)
                when component != null -> removed.add(component.type());
                case Removal removal -> {}
            }
        }
        return new StackPatch(added, removed);
    }

    public int addedCount() {
        int added = 0;
        for (PatchEntry entry : entries) {
            if (entry instanceof AddedEntry) {
                added++;
            }
        }
        return added;
    }

    public int removedCount() {
        return entries.size() - addedCount();
    }
}
