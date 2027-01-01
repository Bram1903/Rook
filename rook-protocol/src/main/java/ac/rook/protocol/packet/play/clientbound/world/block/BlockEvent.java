/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.block;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;

public final class BlockEvent extends ClientboundPacket {
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(0);
    private static final IntField EVENT_TYPE = new IntField(1);
    private static final IntField EVENT_DATA = new IntField(2);
    private static final ObjectField<BlockType> BLOCK_TYPE = new ObjectField<>(3);

    public BlockEvent(FieldValues values) {
        super(values);
    }

    // an id the release does not know is air, as vanilla's registry of blocks gives its default
    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodecByProtocol position = POSITION.as(new BlockPositionCodec());
        codecs.from(
                Release.V1_21_4,
                position,
                EVENT_TYPE.asUnsignedByte(),
                EVENT_DATA.asUnsignedByte(),
                BLOCK_TYPE.as(new RegistryEntryCodecByProtocol<>(new VarIntCodec(), Registries.BLOCK, BlockType.AIR)));
    }

    public int x() {
        return values.blockCoordinateAt(POSITION, Axis.X);
    }

    public int z() {
        return values.blockCoordinateAt(POSITION, Axis.Z);
    }

    public BlockPosition position() {
        return values.objectAt(POSITION);
    }

    public void position(BlockPosition position) {
        values.set(POSITION, position);
    }

    public int eventType() {
        return values.intAt(EVENT_TYPE);
    }

    public void eventType(int eventType) {
        values.set(EVENT_TYPE, eventType);
    }

    public int eventData() {
        return values.intAt(EVENT_DATA);
    }

    public void eventData(int eventData) {
        values.set(EVENT_DATA, eventData);
    }

    public BlockType blockType() {
        return values.objectAt(BLOCK_TYPE);
    }

    public void blockType(BlockType blockType) {
        values.set(BLOCK_TYPE, blockType);
    }
}
