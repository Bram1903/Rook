/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.event;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.optional.OptionalIntCodec;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.damage.DamageType;
import org.jspecify.annotations.Nullable;

public final class DamageEvent extends EntityPacket {
    private static final ObjectField<DamageType> SOURCE_TYPE = new ObjectField<>(1);
    private static final NullableField<Integer> SOURCE_CAUSE_ID = new NullableField<>(2);
    private static final NullableField<Integer> SOURCE_DIRECT_ID = new NullableField<>(3);
    private static final NullableField<Vector3d> SOURCE_POSITION = new NullableField<>(4);

    public DamageEvent(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                ENTITY_ID.asVarInt(),
                SOURCE_TYPE.as(RegistryEntryCodecByProtocol.orMissing(Registries.DAMAGE_TYPE, DamageType.GENERIC)),
                SOURCE_CAUSE_ID.asNullable(new OptionalIntCodec()),
                SOURCE_DIRECT_ID.asNullable(new OptionalIntCodec()),
                SOURCE_POSITION.asOptional(new Vector3dCodec()));
    }

    public DamageType sourceType() {
        return values.objectAt(SOURCE_TYPE);
    }

    public void sourceType(DamageType sourceType) {
        values.set(SOURCE_TYPE, sourceType);
    }

    public @Nullable Integer sourceCauseId() {
        return values.nullableAt(SOURCE_CAUSE_ID);
    }

    public void sourceCauseId(@Nullable Integer sourceCauseId) {
        values.set(SOURCE_CAUSE_ID, sourceCauseId);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        super.mapIds(ids);
        ids.mapOptional(SOURCE_CAUSE_ID);
        ids.mapOptional(SOURCE_DIRECT_ID);
    }
}
