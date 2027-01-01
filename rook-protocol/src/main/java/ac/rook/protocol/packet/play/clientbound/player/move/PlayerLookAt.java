/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.move;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.flag.FlagPart;
import ac.rook.protocol.codec.field.codec.flag.FlagPartsFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.EntityAnchor;

import java.util.List;

public final class PlayerLookAt extends ClientboundPacket {
    private static final ObjectField<EntityAnchor> FROM_ANCHOR = new ObjectField<>(0);
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(1);
    private static final NullableField<Integer> ENTITY_ID = new NullableField<>(2);
    private static final NullableField<EntityAnchor> TO_ANCHOR = new NullableField<>(3);
    private static final int AT_ENTITY = 1;

    public PlayerLookAt(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        Codec<EntityAnchor> anchor = new ConstantCodec<>(
                new VarIntCodec(), OutOfBounds.REJECT, List.of(EntityAnchor.FEET, EntityAnchor.EYES));
        codecs.from(
                Release.V1_21_4,
                FROM_ANCHOR.as(anchor),
                POSITION.as(new Vector3dCodec()),
                new FlagPartsFieldCodec(
                        new BooleanCodec(),
                        List.of(
                                new FlagPart<>(AT_ENTITY, ENTITY_ID, BoxedCodec.ofInt(new VarIntCodec())),
                                new FlagPart<>(AT_ENTITY, TO_ANCHOR, anchor))));
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.mapOptional(ENTITY_ID);
    }
}
