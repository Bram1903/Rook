/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.dimension;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;

public final class DimensionCodecByProtocol implements CodecByProtocol<Dimension> {
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    @Override
    public Codec<Dimension> on(ProtocolIds protocol) {
        return new MappedCodec<>(identifier.on(protocol), Dimension::new, Dimension::identifier);
    }
}
