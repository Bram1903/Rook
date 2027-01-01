/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;

public final class WholeStackCodec implements Codec<HashedStack> {
    private final Codec<ItemStack> stacks;

    public WholeStackCodec(Codec<ItemStack> stacks) {
        this.stacks = stacks;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return stacks.skip(buffer, index, end);
    }

    @Override
    public HashedStack decode(Buffer buffer, int index) {
        return HashedStack.of(stacks.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, HashedStack value) {
        ItemStack stack = value.stack();
        if (stack != null) {
            return stacks.encode(buffer, index, stack);
        }
        if (value.isEmpty()) {
            return stacks.encode(buffer, index, ItemStack.EMPTY);
        }
        throw new IllegalArgumentException("A stack described by its numbers, where this release reads a whole stack");
    }
}
