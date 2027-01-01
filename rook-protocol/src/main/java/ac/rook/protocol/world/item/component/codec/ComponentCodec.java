/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.check.ValueCheck;
import org.jspecify.annotations.Nullable;

public record ComponentCodec<T>(
        DataComponentType<T> type,
        ComponentCodecByProtocol<T> codec,
        boolean nests,
        @Nullable ValueCheck<T> check) {

    public ComponentCodec(DataComponentType<T> type, Codec<T> codec, @Nullable ValueCheck<T> check) {
        this(type, (protocol, parts) -> codec, false, check);
    }

    public ComponentCodec(DataComponentType<T> type, CodecByProtocol<T> codec, @Nullable ValueCheck<T> check) {
        this(type, (protocol, parts) -> codec.on(protocol), false, check);
    }

    public static <T> ComponentCodec<T> nesting(DataComponentType<T> type, ComponentCodecByProtocol<T> codec) {
        return new ComponentCodec<>(type, codec, true, null);
    }
}
