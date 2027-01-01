/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.hud.scoreboard;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.NullableConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.action.ActionFieldCodec;
import ac.rook.protocol.codec.field.codec.action.ActionPart;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.scores.NumberFormatCodecByProtocol;
import ac.rook.protocol.world.scores.ObjectiveRenderType;
import ac.rook.protocol.world.scores.format.NumberFormat;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public final class SetObjective extends ClientboundPacket {
    private static final ObjectField<String> OBJECTIVE_NAME = new ObjectField<>(0);
    private static final NullableField<Action> ACTION = new NullableField<>(1);
    private static final NullableField<Text> DISPLAY_NAME = new NullableField<>(2);
    private static final NullableField<ObjectiveRenderType> RENDER_TYPE = new NullableField<>(3);
    private static final NullableField<NumberFormat> NUMBER_FORMAT = new NullableField<>(4);
    private static final List<ObjectiveRenderType> RENDER_TYPES =
            List.of(ObjectiveRenderType.INTEGER, ObjectiveRenderType.HEARTS);
    private static final List<Action> DISPLAYED = List.of(Action.ADD, Action.CHANGE);

    public SetObjective(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        TextCodecByProtocol text = new TextCodecByProtocol();
        NumberFormatCodecByProtocol numberFormat = new NumberFormatCodecByProtocol();
        FieldCodec name = OBJECTIVE_NAME.as(new StringCodec());
        Codec<ObjectiveRenderType> renderTypeById =
                new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, RENDER_TYPES);
        codecs.from(
                Release.V1_21_4,
                name,
                protocol -> action(List.of(
                        new ActionPart<>(DISPLAY_NAME, text.on(protocol), DISPLAYED),
                        new ActionPart<>(RENDER_TYPE, renderTypeById, DISPLAYED),
                        ActionPart.optional(
                                NUMBER_FORMAT, new OptionalValueCodec<>(numberFormat.on(protocol)), DISPLAYED))));
    }

    public String objectiveName() {
        return values.objectAt(OBJECTIVE_NAME);
    }

    public void objectiveName(String objectiveName) {
        values.set(OBJECTIVE_NAME, objectiveName);
    }

    public @Nullable Action action() {
        return values.nullableAt(ACTION);
    }

    public void action(Action action) {
        values.set(ACTION, action);
    }

    // vanilla's client reads nothing after a method it does not know
    private static FieldCodec action(List<ActionPart<Action, ?>> parts) {
        return new ActionFieldCodec<>(
                ACTION,
                new NullableConstantCodec<>(new ByteCodec(), List.of(Action.ADD, Action.REMOVE, Action.CHANGE)),
                parts);
    }

    public enum Action {
        ADD,
        REMOVE,
        CHANGE;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
