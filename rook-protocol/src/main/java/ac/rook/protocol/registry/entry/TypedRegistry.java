/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.entry;

import ac.rook.protocol.data.TableLibrary;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;

import java.util.function.Function;

public record TypedRegistry<E extends RegistryEntry>(RegistryKey<E> key, String table, Function<Identifier, E> entry) {

    public RegistryEntries<E> entries(TableLibrary library) {
        return new RegistryEntries<>(key, library.table(table), entry);
    }
}
