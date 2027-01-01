/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.container;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.value.data.PotDecorations;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// before 26.3 the sides are up to four items, back, left, right, front, brick or missing as plain, vanilla sends four
public final class PotDecorationsCodec implements Codec<PotDecorations> {
    private static final int SIDES = 4;
    private static final NumberCodec ID = new VarIntCodec();

    private final Codec<ItemStack> item;
    private final ListCodec<ItemStack> sides;
    private final Registry<ItemType> items;

    public PotDecorationsCodec(Codec<ItemStack> item, Registry<ItemType> items) {
        this.item = item;
        this.sides = new ListCodec<>(item, SIDES);
        this.items = items;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return sides.skip(buffer, index, end);
    }

    @Override
    public PotDecorations decode(Buffer buffer, int index) {
        List<ItemStack> read = sides.decode(buffer, index);
        return new PotDecorations(side(read, 0), side(read, 1), side(read, 2), side(read, 3));
    }

    private static @Nullable ItemStack side(List<ItemStack> read, int side) {
        return side < read.size() && !read.get(side).type().equals(ItemType.BRICK) ? read.get(side) : null;
    }

    @Override
    public int encode(Buffer buffer, int index, PotDecorations value) {
        List<@Nullable ItemStack> written = new ArrayList<>(SIDES);
        written.add(value.back());
        written.add(value.left());
        written.add(value.right());
        written.add(value.front());
        int at = ID.encode(buffer, index, SIDES);
        for (ItemStack side : written) {
            at = side == null ? ID.encode(buffer, at, items.idOf(ItemType.BRICK)) : item.encode(buffer, at, side);
        }
        return at;
    }
}
