/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.world.effect.Potion;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.effect.MobEffectInstanceCodecByProtocol;
import ac.rook.protocol.world.item.component.value.effect.PotionContentsCodec;
import ac.rook.protocol.world.item.component.value.effect.SuspiciousStewEffects;

import java.util.List;

public final class EffectComponents implements ComponentGroup {
    private final MobEffectInstanceCodecByProtocol effect = new MobEffectInstanceCodecByProtocol();
    private final RegistryEntryCodecByProtocol<Potion> potion = new RegistryEntryCodecByProtocol<>(Registries.POTION);

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.POTION_CONTENTS,
                        protocol -> new PotionContentsCodec(potion.on(protocol), effect.on(protocol)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.SUSPICIOUS_STEW_EFFECTS,
                        protocol -> new MappedCodec<>(
                                new ListCodec<>(new CompositeCodec<>(
                                        new RegistryEntryCodecByProtocol<>(Registries.MOB_EFFECT).on(protocol),
                                        SuspiciousStewEffects.Entry::effect,
                                        BoxedCodec.ofInt(new VarIntCodec()),
                                        SuspiciousStewEffects.Entry::duration,
                                        SuspiciousStewEffects.Entry::of)),
                                SuspiciousStewEffects::new,
                                SuspiciousStewEffects::effects),
                        null));
    }
}
