/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.effect;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.world.effect.MobEffect;

public final class MobEffectInstanceCodecByProtocol implements CodecByProtocol<MobEffectInstance> {
    private final RegistryEntryCodecByProtocol<MobEffect> effect =
            new RegistryEntryCodecByProtocol<>(Registries.MOB_EFFECT);

    @Override
    public Codec<MobEffectInstance> on(ProtocolIds protocol) {
        return new MobEffectInstanceCodec(effect.on(protocol));
    }
}
