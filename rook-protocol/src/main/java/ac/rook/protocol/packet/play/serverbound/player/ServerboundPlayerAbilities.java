/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.player;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.codec.flag.FlagsFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class ServerboundPlayerAbilities extends ServerboundPacket {
    private static final BooleanField FLYING = new BooleanField(0);
    private static final int FLYING_BIT = 1;

    public ServerboundPlayerAbilities(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, new FlagsFieldCodec(FLYING_BIT, FLYING));
    }

    public boolean flying() {
        return values.booleanAt(FLYING);
    }

    public void flying(boolean flying) {
        values.set(FLYING, flying);
    }
}
