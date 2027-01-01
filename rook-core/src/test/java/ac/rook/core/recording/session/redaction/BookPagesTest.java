/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BookPagesTest {

    private static final String WRITTEN = "minecraft:written_book_content";

    @Test
    void findsNoPagesInATagWithoutABook() {
        CompoundTag sign =
                CompoundTag.builder().put("id", new StringTag("sign")).build();

        assertThat(BookPages.in(sign)).isFalse();
        assertThat(BookPages.in(shelf(book(List.of())))).isFalse();
    }

    @Test
    void leavesOutThePagesOfABookInsideABlockEntityAndKeepsTheRest() {
        CompoundTag shelf = shelf(book(List.of(new StringTag("one"), new StringTag("two"))));

        assertThat(BookPages.in(shelf)).isTrue();
        assertThat(BookPages.without(shelf)).isEqualTo(shelf(book(List.of())));
        assertThat(BookPages.in(BookPages.without(shelf))).isFalse();
    }

    private static CompoundTag shelf(CompoundTag book) {
        CompoundTag item = CompoundTag.builder()
                .put("id", new StringTag("minecraft:written_book"))
                .put("components", CompoundTag.builder().put(WRITTEN, book).build())
                .build();
        return CompoundTag.builder().put("Items", new ListTag(List.of(item))).build();
    }

    private static CompoundTag book(List<Tag> pages) {
        return CompoundTag.builder()
                .put("title", new StringTag("title"))
                .put("pages", new ListTag(pages))
                .build();
    }
}
