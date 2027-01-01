/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.look;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.Rarity;
import ac.rook.protocol.world.item.component.value.text.ItemLoreCodec;

import java.util.List;

public final class NameComponents implements ComponentGroup {
    private static final CodecByProtocol<Text> TEXT = TextCodecByProtocol.ofItem();
    private static final List<Rarity> RARITIES = List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC);

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(DataComponentType.CUSTOM_NAME, TEXT, null),
                new ComponentCodec<>(DataComponentType.ITEM_NAME, TEXT, null),
                new ComponentCodec<>(DataComponentType.LORE, protocol -> new ItemLoreCodec(TEXT.on(protocol)), null),
                new ComponentCodec<>(
                        DataComponentType.RARITY,
                        new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, RARITIES),
                        null));
    }
}
