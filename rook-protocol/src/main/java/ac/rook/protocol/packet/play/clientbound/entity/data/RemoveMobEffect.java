/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

public final class RemoveMobEffect extends EntityPacket {
    private static final NullableField<MobEffect> EFFECT = new NullableField<>(1);

    public RemoveMobEffect(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entityId = ENTITY_ID.asVarInt();
        codecs.from(Release.V1_21_4, entityId, EFFECT.as(new RegistryEntryCodecByProtocol<>(Registries.MOB_EFFECT)));
    }

    public @Nullable MobEffect effect() {
        return values.nullableAt(EFFECT);
    }
}
