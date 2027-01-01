/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.packed;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.nbt.TagCodecByProtocol;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;

public final class PackedRegistryCodecByProtocol implements CodecByProtocol<PackedRegistry> {

    private static final IdentifierCodecByProtocol IDENTIFIER = new IdentifierCodecByProtocol();
    private static final TagCodecByProtocol<Tag> DATA = new TagCodecByProtocol<>(Tag.class);

    @Override
    public Codec<PackedRegistry> on(ProtocolIds protocol) {
        Codec<Identifier> identifier = IDENTIFIER.on(protocol);
        Codec<PackedRegistryEntry> entry = new PackedEntryCodec(identifier, DATA.on(protocol));
        return new CompositeCodec<>(
                identifier,
                PackedRegistry::registry,
                new ListCodec<>(entry),
                PackedRegistry::entries,
                PackedRegistry::new);
    }
}
