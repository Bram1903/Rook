/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores;

import ac.rook.protocol.chat.StyleCodecByProtocol;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.world.scores.format.NumberFormat;

public final class NumberFormatCodecByProtocol implements CodecByProtocol<NumberFormat> {
    private final TextCodecByProtocol text = new TextCodecByProtocol();
    private final StyleCodecByProtocol style = new StyleCodecByProtocol();

    @Override
    public Codec<NumberFormat> on(ProtocolIds protocol) {
        return new NumberFormatCodec(text.on(protocol), style.on(protocol));
    }
}
