/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.player;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.entity.player.input.InputCodec;
import ac.rook.protocol.world.entity.player.input.InputKeys;

public final class PlayerInput extends ServerboundPacket {
    private static final ObjectField<Input> INPUT = new ObjectField<>(0);

    public PlayerInput(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, INPUT.as(new InputCodec(new InputKeys())));
    }

    public Input input() {
        return values.objectAt(INPUT);
    }

    public void input(Input input) {
        values.set(INPUT, input);
    }
}
