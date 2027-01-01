/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.codec.object.ObjectFieldCodec;
import ac.rook.protocol.codec.field.codec.object.ObjectFieldCodecByProtocol;

import java.util.Objects;

public record ObjectField<T>(int index) implements Field {

    public ObjectField {
        Objects.checkIndex(index, MAX_FIELDS);
    }

    public FieldCodec as(Codec<T> codec) {
        return new ObjectFieldCodec<>(index, codec);
    }

    public FieldCodecByProtocol as(CodecByProtocol<T> codec) {
        return new ObjectFieldCodecByProtocol<>(index, codec);
    }
}
