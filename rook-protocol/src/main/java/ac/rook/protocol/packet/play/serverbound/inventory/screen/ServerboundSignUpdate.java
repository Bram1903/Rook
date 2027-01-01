/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory.screen;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.FixedListCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.entity.SignTextSlot;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class ServerboundSignUpdate extends ServerboundPacket {
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(0);
    private static final ObjectField<List<String>> LINES = new ObjectField<>(1);
    private static final NullableField<SignTextSlot> SLOT = new NullableField<>(2);
    private static final int LINE_COUNT = 4;
    private static final int MAX_LINE_CHARACTERS = 384;
    private static final List<SignTextSlot> SLOTS = List.of(SignTextSlot.BACK, SignTextSlot.FRONT);

    public ServerboundSignUpdate(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol position = POSITION.as(new BlockPositionCodec());
        FieldCodec lines = lines(new StringCodec(MAX_LINE_CHARACTERS));
        codecs.from(
                Release.V1_21_4,
                position,
                SLOT.as(new ConstantCodec<>(new BooleanCodec(), OutOfBounds.REJECT, SLOTS)),
                lines);
        codecs.from(
                Release.V26_3,
                position,
                lines,
                SLOT.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, SLOTS)));
    }

    private static FieldCodec lines(Codec<String> line) {
        return LINES.as(new FixedListCodec<>(line, LINE_COUNT));
    }

    public void position(BlockPosition position) {
        values.set(POSITION, position);
    }

    public int x() {
        return values.blockCoordinateAt(POSITION, Axis.X);
    }

    public int y() {
        return values.blockCoordinateAt(POSITION, Axis.Y);
    }

    public int z() {
        return values.blockCoordinateAt(POSITION, Axis.Z);
    }

    public void lines(List<String> lines) {
        values.set(LINES, List.copyOf(lines));
    }

    public @Nullable SignTextSlot slot() {
        return values.nullableAt(SLOT);
    }

    public void slot(SignTextSlot slot) {
        values.set(SLOT, slot);
    }
}
