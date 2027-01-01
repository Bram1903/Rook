/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.type;

import ac.rook.protocol.network.payload.Payloads;
import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public interface PayloadType<P> extends Payloads {

    static <P> PayloadType<P> of(Identifier channel, PayloadCodec<P> codec) {
        return new PluginPayloadType<>(channel, Objects.requireNonNull(codec));
    }

    static PayloadType<byte[]> bytes(Identifier channel) {
        return new PluginPayloadType<>(channel, null);
    }

    Identifier channel();

    @Nullable
    PayloadCodec<P> codec();
}
