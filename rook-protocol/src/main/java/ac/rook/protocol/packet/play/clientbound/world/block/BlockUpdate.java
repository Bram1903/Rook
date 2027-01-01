/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.block;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.codec.BlockStateCodec;
import ac.rook.protocol.world.block.codec.BlockStatesCodecByProtocol;

public final class BlockUpdate extends ClientboundPacket {
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(0);
    private static final ObjectField<BlockState> BLOCK_STATE = new ObjectField<>(1);

    public BlockUpdate(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                POSITION.as(new BlockPositionCodec()),
                BLOCK_STATE.as(new BlockStatesCodecByProtocol<>(BlockStateCodec::new)));
    }

    public BlockState blockState() {
        return values.objectAt(BLOCK_STATE);
    }

    public BlockPosition position() {
        return values.objectAt(POSITION);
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

    public void blockState(BlockState blockState) {
        values.set(BLOCK_STATE, blockState);
    }

    public int blockStateId() {
        return values.sentNumberAt(BLOCK_STATE);
    }
}
