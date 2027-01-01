/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry;

@SuppressWarnings("UnusedTypeParameter")
public final class RegistryKey<E extends RegistryEntry> {
    private final Identifier identifier;

    RegistryKey(Identifier identifier) {
        this.identifier = identifier;
    }

    public Identifier identifier() {
        return identifier;
    }

    @Override
    public String toString() {
        return identifier.toString();
    }
}
