/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.ChunkPositionCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.ChunkPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class SetChunkCacheCenter extends ClientboundPacket {
    private static final ObjectField<ChunkPosition> POSITION = new ObjectField<>(0);

    public SetChunkCacheCenter(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, POSITION.as(new ChunkPositionCodec(new VarIntCodec(), true)));
    }

    public void position(ChunkPosition position) {
        values.set(POSITION, position);
    }

    public int x() {
        return values.blockCoordinateAt(POSITION, Axis.X);
    }

    public int z() {
        return values.blockCoordinateAt(POSITION, Axis.Z);
    }
}
