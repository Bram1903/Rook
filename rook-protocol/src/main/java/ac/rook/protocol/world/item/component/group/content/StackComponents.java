/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.nbt.NbtFormat;
import ac.rook.protocol.nbt.NbtLimits;
import ac.rook.protocol.nbt.RequiredTagCodec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.check.IntegerRange;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.CustomDataCodec;
import ac.rook.protocol.world.item.component.value.tool.UnbreakableCodecByProtocol;

import java.util.List;

public final class StackComponents implements ComponentGroup {
    private static final Codec<Integer> VAR_INT = BoxedCodec.ofInt(new VarIntCodec());

    private static final CodecByProtocol<Tag> CUSTOM_DATA = protocol -> new CustomDataCodec(
            new RequiredTagCodec<>(new TagCodec<>(Tag.class, NbtFormat.of(protocol.protocol()), NbtLimits.PACKET)));

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(DataComponentType.CUSTOM_DATA, CUSTOM_DATA, null),
                new ComponentCodec<>(DataComponentType.MAX_STACK_SIZE, VAR_INT, new IntegerRange(1, 99)),
                new ComponentCodec<>(DataComponentType.MAX_DAMAGE, VAR_INT, new IntegerRange(1, Integer.MAX_VALUE)),
                new ComponentCodec<>(DataComponentType.DAMAGE, VAR_INT, new IntegerRange(0, Integer.MAX_VALUE)),
                new ComponentCodec<>(DataComponentType.UNBREAKABLE, new UnbreakableCodecByProtocol(), null),
                new ComponentCodec<>(DataComponentType.REPAIR_COST, VAR_INT, new IntegerRange(0, Integer.MAX_VALUE)));
    }
}
