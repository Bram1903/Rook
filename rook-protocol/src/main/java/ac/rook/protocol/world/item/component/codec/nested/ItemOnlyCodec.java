/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec.nested;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.codec.StackItems;
import ac.rook.protocol.world.item.stack.ComponentStack;
import ac.rook.protocol.world.item.stack.PatchEntries;

public final class ItemOnlyCodec implements Codec<ItemStack> {
    private static final NumberCodec ID = new VarIntCodec();

    private final StackItems items;

    public ItemOnlyCodec(StackItems items) {
        this.items = items;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return items.skip(buffer, index, end, true);
    }

    @Override
    public ItemStack decode(Buffer buffer, int index) {
        int id = items.id(buffer, index);
        return new ComponentStack(items.components(), items.type(id), id, 1, PatchEntries.EMPTY);
    }

    @Override
    public int encode(Buffer buffer, int index, ItemStack value) {
        if (value.count() != 1
                || !value.patch().added().isEmpty()
                || !value.patch().removed().isEmpty()) {
            throw new IllegalArgumentException("Expected an item alone in this release but got " + value);
        }
        return ID.encode(buffer, index, items.idOf(items.componentStack(value)));
    }
}
