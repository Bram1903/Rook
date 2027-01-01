/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data;

import org.jspecify.annotations.Nullable;

public final class ProtocolTable {
    private final Table table;
    private final int[] entryById;
    private final int[] idByEntry;

    public ProtocolTable(Table table, int[] entryById, int[] idByEntry) {
        this.table = table;
        this.entryById = entryById;
        this.idByEntry = idByEntry;
    }

    public Table table() {
        return table;
    }

    public int size() {
        return entryById.length;
    }

    public int entry(int id) {
        return id >= 0 && id < entryById.length ? entryById[id] : -1;
    }

    public int id(int entry) {
        return entry >= 0 && entry < idByEntry.length ? idByEntry[entry] : -1;
    }

    public @Nullable String name(int id) {
        int entry = entry(id);
        return entry < 0 ? null : table.entry(entry);
    }

    public int idOf(String name) {
        return id(table.numberOf(name));
    }
}
