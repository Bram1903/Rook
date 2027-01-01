/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.codec;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class RegistryEntryCodecByProtocol<E extends RegistryEntry> implements CodecByProtocol<E> {
    private final NumberCodec id;
    private final RegistryKey<E> key;
    private final @Nullable E unknown;
    private final Function<Registry<E>, @Nullable E> missing;

    public RegistryEntryCodecByProtocol(NumberCodec id, RegistryKey<E> key, @Nullable E unknown) {
        this(id, key, unknown, _ -> null);
    }

    private RegistryEntryCodecByProtocol(
            NumberCodec id, RegistryKey<E> key, @Nullable E unknown, Function<Registry<E>, @Nullable E> missing) {
        this.id = id;
        this.key = key;
        this.unknown = unknown;
        this.missing = missing;
    }

    // missing is written in place of an entry the client does not have
    public static <E extends RegistryEntry> RegistryEntryCodecByProtocol<E> orMissing(RegistryKey<E> key, E missing) {
        return new RegistryEntryCodecByProtocol<>(new VarIntCodec(), key, null, _ -> missing);
    }

    // the first entry the client has is written in place of one it does not have
    public static <E extends RegistryEntry> RegistryEntryCodecByProtocol<E> orFirst(RegistryKey<E> key) {
        return new RegistryEntryCodecByProtocol<>(new VarIntCodec(), key, null, registry -> registry.byId(0));
    }

    public RegistryEntryCodecByProtocol(RegistryKey<E> key) {
        this(new VarIntCodec(), key, null);
    }

    @Override
    public Codec<E> on(ProtocolIds protocol) {
        Registry<E> registry = protocol.registries().registry(key);
        return new RegistryEntryCodec<>(id, registry, unknown, missing.apply(registry));
    }
}
