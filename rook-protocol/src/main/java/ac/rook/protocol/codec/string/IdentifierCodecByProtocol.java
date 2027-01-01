/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.string;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;

public final class IdentifierCodecByProtocol implements CodecByProtocol<Identifier> {
    private static final IdentifierCodec BEFORE_26_1 = new IdentifierCodec(IdentifierCheck.V1_21_4);
    private static final IdentifierCodec FROM_26_1 = new IdentifierCodec(IdentifierCheck.V26_1);

    @Override
    public Codec<Identifier> on(ProtocolIds protocol) {
        return protocol.protocol().isAtLeast(Release.V26_1) ? FROM_26_1 : BEFORE_26_1;
    }
}
