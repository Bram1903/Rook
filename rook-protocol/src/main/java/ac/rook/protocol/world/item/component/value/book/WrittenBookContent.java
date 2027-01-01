/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.book;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.collection.UnreadList;

import java.util.List;

public record WrittenBookContent(
        Filterable<String> title, String author, int generation, List<Filterable<Text>> pages, boolean resolved) {
    public WrittenBookContent {
        pages = pages instanceof UnreadList<?> ? pages : List.copyOf(pages);
    }
}
