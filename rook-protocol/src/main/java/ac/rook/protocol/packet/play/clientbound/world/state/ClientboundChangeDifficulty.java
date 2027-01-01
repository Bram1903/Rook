/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.state;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.Difficulty;
import ac.rook.protocol.world.level.DifficultyCodecs;

public final class ClientboundChangeDifficulty extends ClientboundPacket {
    private static final ObjectField<Difficulty> DIFFICULTY = new ObjectField<>(0);
    private static final BooleanField LOCKED = new BooleanField(1);

    public ClientboundChangeDifficulty(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        DifficultyCodecs difficulties = new DifficultyCodecs();
        codecs.from(Release.V1_21_4, DIFFICULTY.as(difficulties.unsignedByte()), LOCKED.asBoolean());
        codecs.from(Release.V1_21_6, DIFFICULTY.as(difficulties.varInt()), LOCKED.asBoolean());
    }
}
