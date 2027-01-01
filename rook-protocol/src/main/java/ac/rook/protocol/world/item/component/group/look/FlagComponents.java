/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.look;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.nbt.TagCodecByProtocol;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.CompoundCodec;
import ac.rook.protocol.world.item.component.value.Unit;
import ac.rook.protocol.world.item.component.value.UnitCodec;

import java.util.List;

public final class FlagComponents implements ComponentGroup {
    private static final Codec<Unit> UNIT = new UnitCodec<>(Unit.INSTANCE);
    private static final TagCodecByProtocol<CompoundTag> COMPOUND = new TagCodecByProtocol<>(CompoundTag.class);
    private static final CompoundTag EMPTY = CompoundTag.builder().build();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(DataComponentType.HIDE_ADDITIONAL_TOOLTIP, UNIT, null),
                unit(DataComponentType.HIDE_TOOLTIP),
                unit(DataComponentType.CREATIVE_SLOT_LOCK),
                new ComponentCodec<>(
                        DataComponentType.ENCHANTMENT_GLINT_OVERRIDE, BoxedCodec.ofBoolean(new BooleanCodec()), null),
                new ComponentCodec<>(
                        DataComponentType.INTANGIBLE_PROJECTILE,
                        protocol -> new MappedCodec<>(
                                new CompoundCodec(COMPOUND.on(protocol)), compound -> Unit.INSTANCE, unit -> EMPTY),
                        null),
                unit(DataComponentType.FIRE_RESISTANT),
                unit(DataComponentType.GLIDER),
                unit(DataComponentType.WAXED));
    }

    private static ComponentCodec<Unit> unit(DataComponentType<Unit> type) {
        return new ComponentCodec<>(type, UNIT, null);
    }
}
