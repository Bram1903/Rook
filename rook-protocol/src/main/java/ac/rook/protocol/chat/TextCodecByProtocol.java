/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.Tag;

public final class TextCodecByProtocol implements CodecByProtocol<Text> {

    private final NbtLimits limits;

    public TextCodecByProtocol() {
        this(NbtLimits.TRUSTED);
    }

    private TextCodecByProtocol(NbtLimits limits) {
        this.limits = limits;
    }

    // the client sends an item's components too, so a text in one has the limits of a packet
    public static TextCodecByProtocol ofItem() {
        return new TextCodecByProtocol(NbtLimits.PACKET);
    }

    @Override
    public TextCodec on(ProtocolIds protocol) {
        return new TextCodec(
                new TagCodec<>(Tag.class, NbtFormat.of(protocol.protocol()).withWrappedLists(), limits));
    }
}
