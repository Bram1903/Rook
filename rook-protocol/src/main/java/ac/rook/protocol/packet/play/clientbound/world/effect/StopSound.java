/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.effect;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.flag.FlagPart;
import ac.rook.protocol.codec.field.codec.flag.FlagPartsFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.sound.SoundSource;
import ac.rook.protocol.world.sound.SoundSourceCodecByProtocol;

import java.util.List;

public final class StopSound extends ClientboundPacket {
    private static final NullableField<SoundSource> SOURCE = new NullableField<>(0);
    private static final NullableField<Identifier> NAME = new NullableField<>(1);
    private static final int HAS_SOURCE = 1;
    private static final int HAS_SOUND = 2;

    public StopSound(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        SoundSourceCodecByProtocol sources = new SoundSourceCodecByProtocol();
        IdentifierCodecByProtocol identifiers = new IdentifierCodecByProtocol();
        codecs.from(
                Release.V1_21_4,
                protocol -> new FlagPartsFieldCodec(
                        new ByteCodec(),
                        List.of(
                                new FlagPart<>(HAS_SOURCE, SOURCE, sources.on(protocol)),
                                new FlagPart<>(HAS_SOUND, NAME, identifiers.on(protocol)))));
    }
}
