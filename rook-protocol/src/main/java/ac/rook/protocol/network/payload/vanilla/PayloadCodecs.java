/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload.vanilla;

import ac.rook.protocol.network.payload.codec.PayloadCodec;
import ac.rook.protocol.network.payload.type.PayloadType;

import java.util.Map;

public final class PayloadCodecs {
    private final PayloadCodec<byte[]> bytes = new BytesPayloadCodec();
    private final Map<PayloadType<?>, PayloadCodec<?>> named = Map.of(
            PayloadType.BRAND, new BrandPayloadCodec(),
            PayloadType.REGISTER, new ChannelNamesPayloadCodec(),
            PayloadType.UNREGISTER, new ChannelNamesPayloadCodec());

    @SuppressWarnings("unchecked")
    public <P> PayloadCodec<P> of(PayloadType<P> type) {
        PayloadCodec<P> plugin = type.codec();
        if (plugin != null) {
            return plugin;
        }
        PayloadCodec<?> codec = named.get(type);
        return (PayloadCodec<P>) (codec != null ? codec : bytes);
    }
}
