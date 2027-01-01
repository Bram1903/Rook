/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.DispatchCodec;
import ac.rook.protocol.codec.composite.DispatchCodec.Kind;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.item.component.value.UnitCodec;
import ac.rook.protocol.world.item.component.value.consume.effect.ApplyStatusEffectsConsumeEffect;
import ac.rook.protocol.world.item.component.value.consume.effect.ClearAllStatusEffectsConsumeEffect;
import ac.rook.protocol.world.item.component.value.consume.effect.ConsumeEffect;
import ac.rook.protocol.world.item.component.value.consume.effect.PlaySoundConsumeEffect;
import ac.rook.protocol.world.item.component.value.consume.effect.RemoveStatusEffectsConsumeEffect;
import ac.rook.protocol.world.item.component.value.consume.effect.TeleportRandomlyConsumeEffect;
import ac.rook.protocol.world.item.component.value.effect.MobEffectInstance;
import ac.rook.protocol.world.sound.SoundEvent;

import java.util.List;

// the kinds in the order vanilla registers consume_effect_type
public final class ConsumeEffectCodecs {
    private static final Codec<Float> FLOAT = BoxedCodec.ofFloat(new FloatCodec());

    public Codec<ConsumeEffect> of(
            Codec<MobEffectInstance> effect,
            Codec<HolderSet<MobEffect>> effects,
            Codec<SoundEvent> sound,
            boolean directionalParticles) {
        return new DispatchCodec<>(List.of(
                new Kind<>(
                        ApplyStatusEffectsConsumeEffect.class,
                        new CompositeCodec<>(
                                new ListCodec<>(effect),
                                ApplyStatusEffectsConsumeEffect::effects,
                                FLOAT,
                                ApplyStatusEffectsConsumeEffect::probability,
                                ApplyStatusEffectsConsumeEffect::new)),
                new Kind<>(
                        RemoveStatusEffectsConsumeEffect.class,
                        new MappedCodec<>(
                                effects,
                                RemoveStatusEffectsConsumeEffect::new,
                                RemoveStatusEffectsConsumeEffect::effects)),
                new Kind<>(
                        ClearAllStatusEffectsConsumeEffect.class,
                        new UnitCodec<>(ClearAllStatusEffectsConsumeEffect.INSTANCE)),
                new Kind<>(TeleportRandomlyConsumeEffect.class, teleport(directionalParticles)),
                new Kind<>(
                        PlaySoundConsumeEffect.class,
                        new MappedCodec<>(sound, PlaySoundConsumeEffect::new, PlaySoundConsumeEffect::sound))));
    }

    // 26.3 adds whether the particles of the teleport point the way it went
    private static Codec<TeleportRandomlyConsumeEffect> teleport(boolean directionalParticles) {
        if (!directionalParticles) {
            return new MappedCodec<>(FLOAT, TeleportRandomlyConsumeEffect::of, TeleportRandomlyConsumeEffect::diameter);
        }
        return new CompositeCodec<>(
                FLOAT,
                TeleportRandomlyConsumeEffect::diameter,
                BoxedCodec.ofBoolean(new BooleanCodec()),
                TeleportRandomlyConsumeEffect::directionalParticles,
                (diameter, directional) -> new TeleportRandomlyConsumeEffect(diameter, directional));
    }
}
