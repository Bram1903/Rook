/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.codec;

import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.sent.KnownIdCodec;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockStates;
import org.jspecify.annotations.Nullable;

public final class BlockStateCodec extends KnownIdCodec<BlockState> {

    private final BlockStates states;

    public BlockStateCodec(BlockStates states) {
        super(new VarIntCodec());
        this.states = states;
    }

    @Override
    protected long idOf(BlockState value) {
        int id = states.idOf(value);
        return id < 0 ? NO_NUMBER : id;
    }

    @Override
    public @Nullable BlockState valueOf(long number) {
        return states.byId((int) number);
    }
}
