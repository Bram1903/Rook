/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.holder;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class EitherHolderCodecByProtocol<T> implements CodecByProtocol<T> {
    private final CodecByProtocol<T> holder;
    private final Function<Identifier, T> byKey;
    private final Function<T, @Nullable Identifier> keyOf;
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    private EitherHolderCodecByProtocol(
            CodecByProtocol<T> holder, Function<Identifier, T> byKey, Function<T, @Nullable Identifier> keyOf) {
        this.holder = holder;
        this.byKey = byKey;
        this.keyOf = keyOf;
    }

    public static <E extends RegistryEntry> EitherHolderCodecByProtocol<E> ofEntry(
            RegistryKey<E> key, Function<Identifier, E> entry) {
        return new EitherHolderCodecByProtocol<>(
                new RegistryEntryCodecByProtocol<>(key), entry, RegistryEntry::identifier);
    }

    public static <E extends RegistryEntry, D> EitherHolderCodecByProtocol<Holder<E, D>> ofHolder(
            CodecByProtocol<Holder<E, D>> holder, Function<Identifier, E> entry) {
        return new EitherHolderCodecByProtocol<>(
                holder, identifier -> Holder.reference(entry.apply(identifier)), stored -> {
                    E referenced = stored.entry();
                    return referenced == null ? null : referenced.identifier();
                });
    }

    @Override
    public Codec<T> on(ProtocolIds protocol) {
        return new EitherHolderCodec<>(holder.on(protocol), identifier.on(protocol), byKey, keyOf);
    }
}
