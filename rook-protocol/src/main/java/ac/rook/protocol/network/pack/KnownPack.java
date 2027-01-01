/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.pack;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.ThreePartCodec;
import ac.rook.protocol.codec.string.StringCodec;

public record KnownPack(String namespace, String id, String version) {

    public static final Codec<KnownPack> CODEC = new ThreePartCodec<>(
            new StringCodec(),
            KnownPack::namespace,
            new StringCodec(),
            KnownPack::id,
            new StringCodec(),
            KnownPack::version,
            KnownPack::new);

    @Override
    public String toString() {
        return namespace + ":" + id + ":" + version;
    }
}
