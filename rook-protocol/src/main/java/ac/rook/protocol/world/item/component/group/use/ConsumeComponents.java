/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.consume.ConsumableCodec;
import ac.rook.protocol.world.item.component.value.consume.ConsumeEffectCodecs;
import ac.rook.protocol.world.item.component.value.consume.DeathProtection;
import ac.rook.protocol.world.item.component.value.consume.FoodCodec;
import ac.rook.protocol.world.item.component.value.consume.ItemUseAnimation;
import ac.rook.protocol.world.item.component.value.consume.UseRemainder;
import ac.rook.protocol.world.item.component.value.consume.effect.ConsumeEffect;
import ac.rook.protocol.world.item.component.value.effect.MobEffectInstanceCodecByProtocol;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;

import java.util.ArrayList;
import java.util.List;

public final class ConsumeComponents implements ComponentGroup {
    private static final List<ItemUseAnimation> BEFORE_1_21_4 = List.of(
            ItemUseAnimation.NONE,
            ItemUseAnimation.EAT,
            ItemUseAnimation.DRINK,
            ItemUseAnimation.BLOCK,
            ItemUseAnimation.BOW,
            ItemUseAnimation.TRIDENT,
            ItemUseAnimation.CROSSBOW,
            ItemUseAnimation.SPYGLASS,
            ItemUseAnimation.TOOT_HORN,
            ItemUseAnimation.BRUSH);

    private final MobEffectInstanceCodecByProtocol effect = new MobEffectInstanceCodecByProtocol();
    private final SoundEventCodecByProtocol sound = new SoundEventCodecByProtocol();
    private final ConsumeEffectCodecs consumeEffects = new ConsumeEffectCodecs();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.CONSUMABLE,
                        protocol -> new ConsumableCodec(
                                new ConstantCodec<>(
                                        new VarIntCodec(), OutOfBounds.ZERO, animations(protocol.protocol())),
                                protocol.protocol().isBefore(Release.V26_4)
                                        ? new RequiredCodec<>(sound.on(protocol))
                                        : new OptionalValueCodec<>(sound.on(protocol)),
                                consumeEffect(protocol)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.DEATH_PROTECTION,
                        protocol -> new MappedCodec<>(
                                new ListCodec<>(consumeEffect(protocol)),
                                DeathProtection::new,
                                DeathProtection::deathEffects),
                        null),
                ComponentCodec.nesting(DataComponentType.FOOD, (protocol, parts) -> {
                    Protocol number = protocol.protocol();
                    return new FoodCodec();
                }),
                ComponentCodec.nesting(
                        DataComponentType.USE_REMAINDER,
                        (protocol, parts) -> new MappedCodec<>(
                                protocol.protocol().isBefore(Release.V26_1) ? parts.stack() : parts.template(),
                                UseRemainder::new,
                                UseRemainder::convertInto)));
    }

    private static List<ItemUseAnimation> animations(Protocol protocol) {
        List<ItemUseAnimation> animations = new ArrayList<>(BEFORE_1_21_4);
        animations.add(ItemUseAnimation.BUNDLE);
        if (protocol.isAtLeast(Release.V1_21_11)) {
            animations.add(ItemUseAnimation.SPEAR);
        }
        return animations;
    }

    private Codec<ConsumeEffect> consumeEffect(ProtocolIds protocol) {
        return consumeEffects.of(
                effect.on(protocol),
                new HolderSetCodecByProtocol<>(Registries.MOB_EFFECT).on(protocol),
                sound.on(protocol),
                protocol.protocol().isAtLeast(Release.V26_3));
    }
}
