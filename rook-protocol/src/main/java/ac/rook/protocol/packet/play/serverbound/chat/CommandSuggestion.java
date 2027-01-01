/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.chat;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class CommandSuggestion extends ServerboundPacket {
    private static final IntField ID = new IntField(0);
    private static final ObjectField<String> COMMAND = new ObjectField<>(1);
    private static final int MAX_CHARACTERS = 32500;

    public CommandSuggestion(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ID.asVarInt(), COMMAND.as(new StringCodec(MAX_CHARACTERS)));
    }

    public String command() {
        return values.objectAt(COMMAND);
    }

    public void command(String command) {
        values.set(COMMAND, command);
    }
}
