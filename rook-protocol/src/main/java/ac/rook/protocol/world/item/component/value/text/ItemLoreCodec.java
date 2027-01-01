/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.text;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;

public final class ItemLoreCodec implements Codec<ItemLore> {
    private static final int MAX_LINES = 256;

    private final ListCodec<Text> lines;

    public ItemLoreCodec(Codec<Text> line) {
        this.lines = new ListCodec<>(line, MAX_LINES);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return lines.skip(buffer, index, end);
    }

    @Override
    public ItemLore decode(Buffer buffer, int index) {
        return ItemLore.of(lines.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, ItemLore value) {
        return lines.encode(buffer, index, value.lines());
    }
}
