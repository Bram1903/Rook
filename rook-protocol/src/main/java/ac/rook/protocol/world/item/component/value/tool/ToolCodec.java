/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.tool;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.block.BlockType;

public final class ToolCodec implements Codec<Tool> {
    private static final NumberCodec SPEED = new FloatCodec();
    private static final NumberCodec DAMAGE = new VarIntCodec();
    private static final NumberCodec FLAG = new BooleanCodec();

    private final ListCodec<Tool.Rule> rules;
    private final boolean creativeFlag;

    // from 1.21.5 a flag follows whether a player in creative mode can break a block with the tool
    public ToolCodec(Codec<HolderSet<BlockType>> blocks, boolean creativeFlag) {
        this.rules = new ListCodec<>(new ToolRuleCodec(blocks));
        this.creativeFlag = creativeFlag;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = rules.skip(buffer, index, end);
        at = at < 0 ? -1 : SPEED.skip(buffer, at, end);
        at = at < 0 ? -1 : DAMAGE.skip(buffer, at, end);
        return at < 0 || !creativeFlag ? at : FLAG.skip(buffer, at, end);
    }

    @Override
    public Tool decode(Buffer buffer, int index) {
        int speedAt = rules.skip(buffer, index, buffer.length());
        int damageAt = speedAt + Float.BYTES;
        Tool tool = new Tool(
                rules.decode(buffer, index),
                Float.intBitsToFloat((int) SPEED.decode(buffer, speedAt)),
                (int) DAMAGE.decode(buffer, damageAt),
                true);
        int flagAt = DAMAGE.skip(buffer, damageAt, buffer.length());
        return creativeFlag ? tool.withCanDestroyBlocksInCreative(FLAG.decode(buffer, flagAt) != 0) : tool;
    }

    @Override
    public int encode(Buffer buffer, int index, Tool value) {
        int at = rules.encode(buffer, index, value.rules());
        at = SPEED.encode(buffer, at, Float.floatToRawIntBits(value.defaultMiningSpeed()));
        at = DAMAGE.encode(buffer, at, value.damagePerBlock());
        return creativeFlag ? FLAG.encode(buffer, at, value.canDestroyBlocksInCreative() ? 1 : 0) : at;
    }
}
