/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.packed.tags;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.Count;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class MappedTagsCodecByProtocol implements CodecByProtocol<List<PackedTags>> {
    private static final IdentifierCodecByProtocol IDENTIFIER = new IdentifierCodecByProtocol();

    @Override
    public Codec<List<PackedTags>> on(ProtocolIds protocol) {
        Codec<Identifier> identifier = IDENTIFIER.on(protocol);
        // before 26.3 vanilla reads a negative count as no ids, and from it fails
        Count count = protocol.protocol().isBefore(Release.V26_3) ? Count.negativeIsNone() : Count.any();
        Codec<List<Integer>> ids = new ListCodec<>(BoxedCodec.ofInt(new VarIntCodec()), count);
        return new ListCodec<>(new CompositeCodec<>(
                identifier,
                PackedTags::registry,
                new MapCodec<>(identifier, ids, Integer.MAX_VALUE),
                PackedTags::tags,
                PackedTags::of));
    }
}
