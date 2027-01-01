/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.SwingAnimationType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.combat.AttackRangeCodec;
import ac.rook.protocol.world.item.component.value.combat.KineticWeaponCodec;
import ac.rook.protocol.world.item.component.value.combat.PiercingWeaponCodec;
import ac.rook.protocol.world.item.component.value.combat.SwingAnimation;
import ac.rook.protocol.world.item.component.value.combat.WeaponCodec;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;

import java.util.List;

public final class CombatComponents implements ComponentGroup {
    private static final Codec<SwingAnimation> SWING = new CompositeCodec<>(
            new ConstantCodec<>(
                    new VarIntCodec(),
                    OutOfBounds.ZERO,
                    List.of(SwingAnimationType.NONE, SwingAnimationType.WHACK, SwingAnimationType.STAB)),
            SwingAnimation::type,
            BoxedCodec.ofInt(new VarIntCodec()),
            SwingAnimation::duration,
            SwingAnimation::new);

    private final SoundEventCodecByProtocol sound = new SoundEventCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.MINIMUM_ATTACK_CHARGE, BoxedCodec.ofFloat(new FloatCodec()), null),
                new ComponentCodec<>(DataComponentType.WEAPON, new WeaponCodec(), null),
                new ComponentCodec<>(DataComponentType.ATTACK_RANGE, new AttackRangeCodec(), null),
                swing(DataComponentType.SWING_ANIMATION),
                swing(DataComponentType.ATTACK_ANIMATION),
                swing(DataComponentType.INTERACT_ANIMATION),
                new ComponentCodec<>(
                        DataComponentType.KINETIC_WEAPON, protocol -> new KineticWeaponCodec(sound.on(protocol)), null),
                new ComponentCodec<>(
                        DataComponentType.PIERCING_WEAPON,
                        protocol -> new PiercingWeaponCodec(sound.on(protocol)),
                        null),
                new ComponentCodec<>(DataComponentType.BREAK_SOUND, sound, null));
    }

    private static ComponentCodec<SwingAnimation> swing(DataComponentType<SwingAnimation> type) {
        return new ComponentCodec<>(type, SWING, null);
    }
}
