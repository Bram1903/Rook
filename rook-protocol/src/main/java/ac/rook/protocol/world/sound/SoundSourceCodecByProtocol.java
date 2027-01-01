/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.release.Release;

import java.util.List;
import java.util.stream.Stream;

public final class SoundSourceCodecByProtocol implements CodecByProtocol<SoundSource> {
    private static final List<SoundSource> BEFORE_1_21_6 = List.of(
            SoundSource.MASTER,
            SoundSource.MUSIC,
            SoundSource.RECORDS,
            SoundSource.WEATHER,
            SoundSource.BLOCKS,
            SoundSource.HOSTILE,
            SoundSource.NEUTRAL,
            SoundSource.PLAYERS,
            SoundSource.AMBIENT,
            SoundSource.VOICE);
    private static final Codec<SoundSource> WITHOUT_UI =
            new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, BEFORE_1_21_6);
    private static final Codec<SoundSource> WITH_UI = new ConstantCodec<>(
            new VarIntCodec(),
            OutOfBounds.REJECT,
            Stream.concat(BEFORE_1_21_6.stream(), Stream.of(SoundSource.UI)).toList());

    @Override
    public Codec<SoundSource> on(ProtocolIds protocol) {
        return protocol.protocol().isBefore(Release.V1_21_6) ? WITHOUT_UI : WITH_UI;
    }
}
