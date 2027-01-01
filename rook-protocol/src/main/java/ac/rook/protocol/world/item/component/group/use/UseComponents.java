/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.check.IntegerRange;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.OminousBottleAmplifier;
import ac.rook.protocol.world.item.component.value.enchantment.Enchantable;
import ac.rook.protocol.world.item.component.value.use.UseCooldownCodec;
import ac.rook.protocol.world.item.component.value.use.UseEffectsCodec;

import java.util.List;

public final class UseComponents implements ComponentGroup {
    private static final Codec<Integer> VAR_INT = BoxedCodec.ofInt(new VarIntCodec());

    @Override
    public List<ComponentCodec<?>> components() {
        IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
        return List.of(
                new ComponentCodec<>(DataComponentType.USE_EFFECTS, new UseEffectsCodec(), null),
                new ComponentCodec<>(
                        DataComponentType.USE_COOLDOWN,
                        protocol -> new UseCooldownCodec(identifier.on(protocol)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.ENCHANTABLE,
                        new MappedCodec<>(VAR_INT, Enchantable::new, Enchantable::value),
                        null),
                new ComponentCodec<>(
                        DataComponentType.ADDITIONAL_TRADE_COST, VAR_INT, new IntegerRange(0, Integer.MAX_VALUE)),
                new ComponentCodec<>(
                        DataComponentType.POTION_DURATION_SCALE, BoxedCodec.ofFloat(new FloatCodec()), null),
                new ComponentCodec<>(
                        DataComponentType.OMINOUS_BOTTLE_AMPLIFIER,
                        protocol ->
                                new MappedCodec<>(VAR_INT, OminousBottleAmplifier::new, OminousBottleAmplifier::value),
                        null));
    }
}
