/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.type;

import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

record PluginPayloadType<P>(Identifier channel, @Nullable PayloadCodec<P> codec) implements PayloadType<P> {

    PluginPayloadType {
        Objects.requireNonNull(channel);
    }

    @Override
    public String toString() {
        return "PayloadType[" + channel + (codec == null ? ", bytes]" : "]");
    }
}
