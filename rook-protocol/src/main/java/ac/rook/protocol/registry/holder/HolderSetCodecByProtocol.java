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
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;

public final class HolderSetCodecByProtocol<E extends RegistryEntry> implements CodecByProtocol<HolderSet<E>> {
    private final RegistryKey<E> key;
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    public HolderSetCodecByProtocol(RegistryKey<E> key) {
        this.key = key;
    }

    @Override
    public Codec<HolderSet<E>> on(ProtocolIds protocol) {
        return new HolderSetCodec<>(protocol.registries().registry(key), identifier.on(protocol));
    }
}
