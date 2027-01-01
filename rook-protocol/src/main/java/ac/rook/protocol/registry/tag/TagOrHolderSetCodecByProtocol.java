/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.tag;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.release.Release;

public final class TagOrHolderSetCodecByProtocol<E extends RegistryEntry> implements CodecByProtocol<HolderSet<E>> {
    private final HolderSetCodecByProtocol<E> set;
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    public TagOrHolderSetCodecByProtocol(RegistryKey<E> key) {
        this.set = new HolderSetCodecByProtocol<>(key);
    }

    @Override
    public Codec<HolderSet<E>> on(ProtocolIds protocol) {
        return protocol.protocol().isAtLeast(Release.V26_1)
                ? set.on(protocol)
                : new TagSetCodec<>(identifier.on(protocol));
    }
}
