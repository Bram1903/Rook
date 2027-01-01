/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.hud;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.action.ActionFieldCodec;
import ac.rook.protocol.codec.field.codec.action.ActionPart;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.FlagBitsCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.boss.BossBarColor;
import ac.rook.protocol.world.boss.BossBarOverlay;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class BossEvent extends ClientboundPacket {
    private static final ObjectField<UUID> ID = new ObjectField<>(0);
    private static final ObjectField<Operation> OPERATION = new ObjectField<>(1);
    private static final NullableField<Text> NAME = new NullableField<>(2);
    private static final NullableField<Float> PROGRESS = new NullableField<>(3);
    private static final NullableField<BossBarColor> COLOR = new NullableField<>(4);
    private static final NullableField<BossBarOverlay> OVERLAY = new NullableField<>(5);
    private static final NullableField<Integer> FLAGS = new NullableField<>(6);
    private static final List<Operation> OPERATIONS = List.of(
            Operation.ADD,
            Operation.REMOVE,
            Operation.UPDATE_PROGRESS,
            Operation.UPDATE_NAME,
            Operation.UPDATE_STYLE,
            Operation.UPDATE_PROPERTIES);
    private static final List<BossBarColor> COLORS = List.of(
            BossBarColor.PINK,
            BossBarColor.BLUE,
            BossBarColor.RED,
            BossBarColor.GREEN,
            BossBarColor.YELLOW,
            BossBarColor.PURPLE,
            BossBarColor.WHITE);
    private static final List<BossBarOverlay> OVERLAYS = List.of(
            BossBarOverlay.PROGRESS,
            BossBarOverlay.NOTCHED_6,
            BossBarOverlay.NOTCHED_10,
            BossBarOverlay.NOTCHED_12,
            BossBarOverlay.NOTCHED_20);

    public BossEvent(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec id = ID.as(new UuidCodec());
        TextCodecByProtocol text = new TextCodecByProtocol();
        codecs.from(
                Release.V1_21_4,
                id,
                protocol -> operation(text.on(protocol), new FlagBitsCodec(new UnsignedByteCodec(), 0, 1, 2)));
    }

    public UUID id() {
        return values.objectAt(ID);
    }

    public void id(UUID id) {
        values.set(ID, id);
    }

    public Operation operation() {
        return values.objectAt(OPERATION);
    }

    public void operation(Operation operation) {
        values.set(OPERATION, operation);
    }

    private static FieldCodec operation(Codec<Text> text, NumberCodec flags) {
        Operation add = Operation.ADD;
        Operation style = Operation.UPDATE_STYLE;
        return new ActionFieldCodec<>(
                OPERATION,
                new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, OPERATIONS),
                List.of(
                        new ActionPart<>(NAME, text, List.of(add, Operation.UPDATE_NAME)),
                        new ActionPart<>(
                                PROGRESS,
                                BoxedCodec.ofFloat(new FloatCodec()),
                                List.of(add, Operation.UPDATE_PROGRESS)),
                        new ActionPart<>(
                                COLOR,
                                new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, COLORS),
                                List.of(add, style)),
                        new ActionPart<>(
                                OVERLAY,
                                new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, OVERLAYS),
                                List.of(add, style)),
                        new ActionPart<>(FLAGS, BoxedCodec.ofInt(flags), List.of(add, Operation.UPDATE_PROPERTIES))));
    }

    public enum Operation {
        ADD,
        REMOVE,
        UPDATE_PROGRESS,
        UPDATE_NAME,
        UPDATE_STYLE,
        UPDATE_PROPERTIES;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
