/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.mob;

import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.mob.MobVisibility;
import ac.rook.protocol.world.item.component.value.mob.VillagerFood;

import java.util.List;

public final class MobComponents implements ComponentGroup {

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.MOB_VISIBILITY,
                        protocol -> new CompositeCodec<>(
                                new HolderSetCodecByProtocol<>(Registries.ENTITY_TYPE).on(protocol),
                                MobVisibility::targetingEntityTypes,
                                BoxedCodec.ofFloat(new FloatCodec()),
                                MobVisibility::visibility,
                                MobVisibility::new),
                        null),
                new ComponentCodec<>(
                        DataComponentType.VILLAGER_FOOD,
                        new MappedCodec<>(
                                BoxedCodec.ofInt(new VarIntCodec()), VillagerFood::new, VillagerFood::nutrition),
                        null));
    }
}
