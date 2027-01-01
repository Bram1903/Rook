/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.tool;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.block.BlockType;

final class ToolRuleCodec implements Codec<Tool.Rule> {
    private static final NullableCodec<Float> SPEED = new OptionalValueCodec<>(BoxedCodec.ofFloat(new FloatCodec()));
    private static final NullableCodec<Boolean> DROPS =
            new OptionalValueCodec<>(BoxedCodec.ofBoolean(new BooleanCodec()));

    private final Codec<HolderSet<BlockType>> blocks;

    ToolRuleCodec(Codec<HolderSet<BlockType>> blocks) {
        this.blocks = blocks;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = blocks.skip(buffer, index, end);
        at = at < 0 ? -1 : SPEED.skip(buffer, at, end);
        return at < 0 ? -1 : DROPS.skip(buffer, at, end);
    }

    @Override
    public Tool.Rule decode(Buffer buffer, int index) {
        int speedAt = blocks.skip(buffer, index, buffer.length());
        int dropsAt = SPEED.skip(buffer, speedAt, buffer.length());
        return Tool.Rule.of(blocks.decode(buffer, index))
                .withSpeed(SPEED.decode(buffer, speedAt))
                .withCorrectForDrops(DROPS.decode(buffer, dropsAt));
    }

    @Override
    public int encode(Buffer buffer, int index, Tool.Rule value) {
        int at = blocks.encode(buffer, index, value.blocks());
        at = SPEED.encode(buffer, at, value.speed());
        return DROPS.encode(buffer, at, value.correctForDrops());
    }
}
