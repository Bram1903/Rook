/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.codec;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.world.block.BlockStates;

import java.util.function.Function;

public final class BlockStatesCodecByProtocol<T> implements CodecByProtocol<T> {
    private final Function<BlockStates, Codec<T>> codec;

    public BlockStatesCodecByProtocol(Function<BlockStates, Codec<T>> codec) {
        this.codec = codec;
    }

    @Override
    public Codec<T> on(ProtocolIds protocol) {
        return codec.apply(protocol.blockStates());
    }
}
