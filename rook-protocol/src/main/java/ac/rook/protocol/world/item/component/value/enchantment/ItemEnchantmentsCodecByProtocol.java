/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.enchantment;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.RangeCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.enchantment.Enchantment;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ItemEnchantmentsCodecByProtocol implements CodecByProtocol<ItemEnchantments> {
    private static final int MAX_LEVEL = 255;
    // vanilla fails on a level outside 0 to 255
    private static final Codec<Integer> LEVEL = BoxedCodec.ofInt(new RangeCodec(new VarIntCodec(), MAX_LEVEL));

    private final RegistryEntryCodecByProtocol<Enchantment> enchantment =
            new RegistryEntryCodecByProtocol<>(Registries.ENCHANTMENT);

    @Override
    public Codec<ItemEnchantments> on(ProtocolIds protocol) {
        Codec<Map<Enchantment, Integer>> levels = new MapCodec<>(enchantment.on(protocol), LEVEL, Integer.MAX_VALUE);
        Registry<Enchantment> registry = protocol.registries().registry(Registries.ENCHANTMENT);
        if (protocol.protocol().isAtLeast(Release.V1_21_5)) {
            return new MappedCodec<>(levels, ItemEnchantments::of, value -> known(value, registry));
        }
        return new CompositeCodec<>(
                levels,
                value -> known(value, registry),
                BoxedCodec.ofBoolean(new BooleanCodec()),
                ItemEnchantments::showInTooltip,
                (read, shown) -> ItemEnchantments.of(read).withShowInTooltip(shown));
    }

    // an item goes without an enchantment the client does not have
    private static Map<Enchantment, Integer> known(ItemEnchantments value, Registry<Enchantment> registry) {
        Map<Enchantment, Integer> levels = value.levels();
        if (levels.keySet().stream().allMatch(registry::contains)) {
            return levels;
        }
        Map<Enchantment, Integer> known = new LinkedHashMap<>(levels);
        known.keySet().removeIf(enchantment -> !registry.contains(enchantment));
        return known;
    }
}
