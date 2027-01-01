/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.light.LightData;
import ac.rook.protocol.world.level.light.LightDataCodec;

public final class LightUpdate extends ClientboundPacket {
    private static final IntField CHUNK_X = new IntField(0);
    private static final IntField CHUNK_Z = new IntField(1);
    private static final ObjectField<LightData> LIGHT = new ObjectField<>(2);

    public LightUpdate(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                CHUNK_X.asVarInt(),
                CHUNK_Z.asVarInt(),
                protocol -> LIGHT.as(LightDataCodec.of(protocol.protocol())));
    }

    public void light(LightData light) {
        values.set(LIGHT, light);
    }
}
