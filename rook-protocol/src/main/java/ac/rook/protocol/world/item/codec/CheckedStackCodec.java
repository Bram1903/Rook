/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.check.IntegerRange;
import ac.rook.protocol.world.item.component.check.ValueCheck;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.codec.ComponentCodecs;

public final class CheckedStackCodec implements Codec<ItemStack> {
    private final Codec<ItemStack> codec;
    private final ComponentCodecs codecs;
    private final IntegerRange count;

    public CheckedStackCodec(Codec<ItemStack> codec, ComponentCodecs codecs, IntegerRange count) {
        this.codec = codec;
        this.codecs = codecs;
        this.count = count;
    }

    // vanilla's server writes a stack a client made as it saves one, and drops the packet where that fails
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = codec.skip(buffer, index, end);
        if (next < 0) {
            return -1;
        }
        ItemStack stack = codec.decode(buffer, index);
        return stack.isEmpty() || accepts(stack) ? next : -1;
    }

    private boolean accepts(ItemStack stack) {
        if (!count.accepts(stack.count())) {
            return false;
        }
        for (DataComponentType<?> component : stack.patch().added()) {
            if (!accepts(stack, component)) {
                return false;
            }
        }
        return true;
    }

    private <T> boolean accepts(ItemStack stack, DataComponentType<T> component) {
        ComponentCodec<T> codec = codecs.of(component);
        ValueCheck<T> check = codec == null ? null : codec.check();
        T value = stack.get(component);
        return check == null || value == null || check.accepts(value);
    }

    @Override
    public ItemStack decode(Buffer buffer, int index) {
        return codec.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, ItemStack value) {
        return codec.encode(buffer, index, value);
    }
}
