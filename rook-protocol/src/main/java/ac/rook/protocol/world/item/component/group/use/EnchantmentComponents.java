/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.enchantment.ItemEnchantmentsCodecByProtocol;

import java.util.List;

public final class EnchantmentComponents implements ComponentGroup {
    private final ItemEnchantmentsCodecByProtocol enchantments = new ItemEnchantmentsCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(DataComponentType.ENCHANTMENTS, enchantments, null),
                new ComponentCodec<>(DataComponentType.STORED_ENCHANTMENTS, enchantments, null));
    }
}
