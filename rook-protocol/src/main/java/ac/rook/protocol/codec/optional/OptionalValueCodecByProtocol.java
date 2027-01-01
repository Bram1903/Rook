/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.optional;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;

public final class OptionalValueCodecByProtocol<T> implements NullableCodecByProtocol<T> {
    private final CodecByProtocol<T> codec;

    public OptionalValueCodecByProtocol(CodecByProtocol<T> codec) {
        this.codec = codec;
    }

    @Override
    public NullableCodec<T> on(ProtocolIds protocol) {
        return new OptionalValueCodec<>(codec.on(protocol));
    }
}
