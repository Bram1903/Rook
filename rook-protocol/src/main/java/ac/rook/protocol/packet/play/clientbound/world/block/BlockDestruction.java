/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.block;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;

public final class BlockDestruction extends EntityPacket {
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(1);
    private static final IntField PROGRESS = new IntField(2);

    public BlockDestruction(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                ENTITY_ID.asVarInt(),
                POSITION.as(new BlockPositionCodec()),
                PROGRESS.asUnsignedByte());
    }

    public BlockPosition position() {
        return values.objectAt(POSITION);
    }

    public void position(BlockPosition position) {
        values.set(POSITION, position);
    }

    public int progress() {
        return values.intAt(PROGRESS);
    }

    public void progress(int progress) {
        values.set(PROGRESS, progress);
    }
}
