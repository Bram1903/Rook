/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.codec;

import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.sent.KnownIdCodec;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import org.jspecify.annotations.Nullable;

public final class RegistryEntryCodec<E extends RegistryEntry> extends KnownIdCodec<E> {

    private final Registry<E> registry;
    private final @Nullable E unknown;
    private final @Nullable E missing;

    public RegistryEntryCodec(NumberCodec id, Registry<E> registry, @Nullable E unknown) {
        this(id, registry, unknown, null);
    }

    // missing is written in place of an entry the registry does not have
    RegistryEntryCodec(NumberCodec id, Registry<E> registry, @Nullable E unknown, @Nullable E missing) {
        super(id);
        this.registry = registry;
        this.unknown = unknown;
        this.missing = missing;
    }

    @Override
    protected long idOf(E value) {
        int id = registry.idOf(value);
        if (id < 0 && missing != null) {
            id = registry.idOf(missing);
        }
        return id < 0 ? NO_NUMBER : id;
    }

    @Override
    public @Nullable E valueOf(long number) {
        boolean anInt = number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE;
        E entry = anInt ? registry.byId((int) number) : null;
        return entry == null ? unknown : entry;
    }
}
