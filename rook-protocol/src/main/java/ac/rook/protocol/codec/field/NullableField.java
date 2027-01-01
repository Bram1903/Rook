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
import ac.rook.protocol.codec.field.codec.object.NullableFieldCodec;
import ac.rook.protocol.codec.field.codec.object.NullableFieldCodecByProtocol;
import ac.rook.protocol.codec.field.codec.object.ObjectFieldCodec;
import ac.rook.protocol.codec.field.codec.object.ObjectFieldCodecByProtocol;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.NullableCodecByProtocol;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodecByProtocol;

import java.util.Objects;

public record NullableField<T>(int index) implements Field {

    public NullableField {
        Objects.checkIndex(index, MAX_FIELDS);
    }

    public FieldCodec as(Codec<T> codec) {
        return new ObjectFieldCodec<>(index, codec);
    }

    public FieldCodecByProtocol as(CodecByProtocol<T> codec) {
        return new ObjectFieldCodecByProtocol<>(index, codec);
    }

    public FieldCodec asNullable(NullableCodec<T> codec) {
        return new NullableFieldCodec<>(this, codec);
    }

    public FieldCodecByProtocol asNullable(NullableCodecByProtocol<T> codec) {
        return new NullableFieldCodecByProtocol<>(this, codec);
    }

    public FieldCodec asOptional(Codec<T> codec) {
        return asNullable(new OptionalValueCodec<>(codec));
    }

    public FieldCodecByProtocol asOptional(CodecByProtocol<T> codec) {
        return asNullable(new OptionalValueCodecByProtocol<>(codec));
    }
}
