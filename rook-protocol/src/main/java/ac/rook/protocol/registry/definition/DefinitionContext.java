/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.protocol.OldNames;
import ac.rook.protocol.release.Protocol;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class DefinitionContext {
    private final Protocol protocol;
    private final Map<RegistryKey<?>, OldNames<?>> oldNames;

    public DefinitionContext(Protocol protocol, Map<RegistryKey<?>, OldNames<?>> oldNames) {
        this.protocol = protocol;
        this.oldNames = oldNames;
    }

    public Protocol protocol() {
        return protocol;
    }

    public <E extends RegistryEntry> @Nullable E entry(Identifier name) {
        @SuppressWarnings("unchecked")
        OldNames<E> names = (OldNames<E>) oldNames.get(Registries.SOUND_EVENT);
        return names == null ? null : names.entryOf(name);
    }
}
