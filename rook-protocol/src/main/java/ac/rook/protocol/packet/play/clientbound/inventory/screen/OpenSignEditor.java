/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory.screen;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.entity.SignTextSlot;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class OpenSignEditor extends ClientboundPacket {
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(0);
    private static final NullableField<SignTextSlot> SLOT = new NullableField<>(1);
    private static final List<SignTextSlot> SLOTS = List.of(SignTextSlot.BACK, SignTextSlot.FRONT);

    public OpenSignEditor(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol position = POSITION.as(new BlockPositionCodec());
        codecs.from(
                Release.V1_21_4, position, SLOT.as(new ConstantCodec<>(new BooleanCodec(), OutOfBounds.REJECT, SLOTS)));
        codecs.from(Release.V26_3, position, SLOT.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, SLOTS)));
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

    public @Nullable SignTextSlot slot() {
        return values.nullableAt(SLOT);
    }

    public void slot(@Nullable SignTextSlot slot) {
        values.set(SLOT, slot);
    }
}
