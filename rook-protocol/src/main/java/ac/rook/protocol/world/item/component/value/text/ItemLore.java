/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.text;

import ac.rook.protocol.chat.Text;

import java.util.List;

public record ItemLore(List<Text> lines) {
    public static final ItemLore EMPTY = new ItemLore(List.of());

    public ItemLore {
        lines = List.copyOf(lines);
    }

    public static ItemLore of(List<Text> lines) {
        return lines.isEmpty() ? EMPTY : new ItemLore(lines);
    }

    @Override
    public String toString() {
        return lines.toString();
    }
}
