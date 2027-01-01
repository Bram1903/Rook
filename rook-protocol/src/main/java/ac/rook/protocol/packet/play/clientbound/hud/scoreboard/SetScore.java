/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.hud.scoreboard;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.scores.NumberFormatCodecByProtocol;
import ac.rook.protocol.world.scores.format.NumberFormat;
import org.jspecify.annotations.Nullable;

public final class SetScore extends ClientboundPacket {
    private static final ObjectField<String> OWNER = new ObjectField<>(0);
    private static final NullableField<String> OBJECTIVE_NAME = new NullableField<>(2);
    private static final NullableField<Integer> SCORE = new NullableField<>(3);
    private static final NullableField<Text> DISPLAY_NAME = new NullableField<>(4);
    private static final NullableField<NumberFormat> NUMBER_FORMAT = new NullableField<>(5);
    private static final BoxedCodec<Integer> SCORE_CODEC = BoxedCodec.ofInt(new VarIntCodec());

    public SetScore(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        StringCodec name = new StringCodec();
        TextCodecByProtocol text = new TextCodecByProtocol();
        codecs.from(
                Release.V1_21_4,
                OWNER.as(name),
                OBJECTIVE_NAME.as(name),
                SCORE.as(SCORE_CODEC),
                DISPLAY_NAME.asOptional(text::on),
                NUMBER_FORMAT.asOptional(new NumberFormatCodecByProtocol()));
    }

    public String owner() {
        return values.objectAt(OWNER);
    }

    public void owner(String owner) {
        values.set(OWNER, owner);
    }

    public @Nullable String objectiveName() {
        return values.nullableAt(OBJECTIVE_NAME);
    }

    public void objectiveName(String objectiveName) {
        values.set(OBJECTIVE_NAME, objectiveName);
    }
}
