/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory.screen;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.effect.MobEffect;

public final class SetBeacon extends ServerboundPacket {
    private static final NullableField<MobEffect> PRIMARY = new NullableField<>(0);
    private static final NullableField<MobEffect> SECONDARY = new NullableField<>(1);

    public SetBeacon(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        RegistryEntryCodecByProtocol<MobEffect> effect = new RegistryEntryCodecByProtocol<>(Registries.MOB_EFFECT);
        codecs.from(Release.V1_21_4, PRIMARY.asOptional(effect), SECONDARY.asOptional(effect));
    }
}
