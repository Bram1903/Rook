/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.vanilla;

import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.network.payload.codec.PayloadReader;
import ac.rook.protocol.network.payload.codec.PayloadWriter;

final class BytesPayloadCodec implements PayloadCodec<byte[]> {
    private static final int MAX_BYTES = 1_048_576;

    @Override
    public byte[] decode(PayloadReader in) {
        return in.readRemaining(MAX_BYTES);
    }

    @Override
    public void encode(PayloadWriter out, byte[] payload) {
        out.writeBytes(payload);
    }
}
