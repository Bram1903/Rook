/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.codec;

public interface PayloadCodec<P> {

    P decode(PayloadReader in);

    void encode(PayloadWriter out, P payload);
}
