/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.vanilla;

import ac.rook.protocol.network.payload.BrandPayload;
import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.network.payload.codec.PayloadReader;
import ac.rook.protocol.network.payload.codec.PayloadWriter;

final class BrandPayloadCodec implements PayloadCodec<BrandPayload> {
    private static final int MAX_CHARACTERS = Short.MAX_VALUE;

    @Override
    public BrandPayload decode(PayloadReader in) {
        return BrandPayload.of(in.readString(MAX_CHARACTERS));
    }

    @Override
    public void encode(PayloadWriter out, BrandPayload payload) {
        out.writeString(payload.brand());
    }
}
