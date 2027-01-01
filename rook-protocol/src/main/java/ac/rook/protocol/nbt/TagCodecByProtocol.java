/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.nbt.tag.Tag;
import org.jspecify.annotations.Nullable;

public final class TagCodecByProtocol<T extends Tag> implements CodecByProtocol<@Nullable T> {
    private final Class<T> root;

    public TagCodecByProtocol(Class<T> root) {
        this.root = root;
    }

    @Override
    public TagCodec<T> on(ProtocolIds protocol) {
        return new TagCodec<>(root, NbtFormat.of(protocol.protocol()), NbtLimits.PACKET);
    }
}
