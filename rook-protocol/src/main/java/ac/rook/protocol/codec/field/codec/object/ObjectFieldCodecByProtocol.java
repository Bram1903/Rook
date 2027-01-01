/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.object;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;

public record ObjectFieldCodecByProtocol<T>(int field, CodecByProtocol<T> codec) implements FieldCodecByProtocol {

    @Override
    public FieldCodec on(ProtocolIds protocol) {
        return new ObjectFieldCodec<>(field, codec.on(protocol));
    }
}
