/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.RequiredTagCodec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;

public final class StyleCodecByProtocol implements CodecByProtocol<CompoundTag> {

    @Override
    public Codec<CompoundTag> on(ProtocolIds protocol) {
        return new RequiredTagCodec<>(new TagCodec<>(
                CompoundTag.class, NbtFormat.of(protocol.protocol()).withWrappedLists(), NbtLimits.TRUSTED));
    }
}
