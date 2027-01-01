/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.chat;

import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.List;
import java.util.Locale;

public final class CustomChatCompletions extends ClientboundPacket {
    private static final ObjectField<Action> ACTION = new ObjectField<>(0);
    private static final ObjectField<List<String>> ENTRIES = new ObjectField<>(1);
    private static final List<Action> ACTIONS = List.of(Action.ADD, Action.REMOVE, Action.SET);

    public CustomChatCompletions(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entries = ENTRIES.as(new ListCodec<>(new StringCodec()));
        codecs.from(
                Release.V1_21_4,
                ACTION.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, ACTIONS)),
                entries);
        codecs.from(
                Release.V26_3, ACTION.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, ACTIONS)), entries);
    }

    public enum Action {
        ADD,
        REMOVE,
        SET;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
