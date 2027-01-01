/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class PickItemFromBlock extends ServerboundPacket {
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(0);
    private static final BooleanField INCLUDE_DATA = new BooleanField(1);

    public PickItemFromBlock(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, POSITION.as(new BlockPositionCodec()), INCLUDE_DATA.asBoolean());
    }

    public void position(BlockPosition position) {
        values.set(POSITION, position);
    }
}
