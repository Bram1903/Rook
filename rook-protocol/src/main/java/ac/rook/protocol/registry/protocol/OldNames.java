/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.protocol;

import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.entry.RegistryEntries;
import org.jspecify.annotations.Nullable;

public final class OldNames<E extends RegistryEntry> {
    private final ProtocolTable table;
    private final @Nullable ProtocolTable oldNames;
    private final RegistryEntries<E> entries;

    // the old names of a protocol are listed by id, and only where the name then differs from today's
    public OldNames(ProtocolTable table, @Nullable ProtocolTable oldNames, RegistryEntries<E> entries) {
        this.table = table;
        this.oldNames = oldNames;
        this.entries = entries;
    }

    public Identifier nameOf(E entry) {
        int oldName = oldName(table.id(entries.numberOf(entry)));
        return oldName < 0 || oldNames == null
                ? entry.identifier()
                : Identifier.parse(oldNames.table().entry(oldName));
    }

    public @Nullable E entryOf(Identifier name) {
        String stored = storedName(name);
        int renamed = oldNames == null ? -1 : oldNames.idOf(stored);
        if (renamed >= 0) {
            return entry(renamed);
        }
        int id = table.idOf(stored);
        return id < 0 || oldName(id) >= 0 ? null : entry(id);
    }

    private int oldName(int id) {
        return id < 0 || oldNames == null ? -1 : oldNames.entry(id);
    }

    private @Nullable E entry(int id) {
        int number = table.entry(id);
        return number < 0 ? null : entries.entry(number);
    }

    private static String storedName(Identifier identifier) {
        return identifier.namespace().equals(Identifier.DEFAULT_NAMESPACE) ? identifier.path() : identifier.toString();
    }
}
