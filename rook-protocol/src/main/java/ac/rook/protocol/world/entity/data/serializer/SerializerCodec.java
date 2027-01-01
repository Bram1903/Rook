/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer;

import ac.rook.protocol.codec.optional.NullableCodecByProtocol;

public record SerializerCodec<T>(String name, Class<?> type, NullableCodecByProtocol<T> codec) {

    public static <T> SerializerCodec<T> of(String name, Class<? super T> type, NullableCodecByProtocol<T> codec) {
        return new SerializerCodec<>(name, type, codec);
    }
}
