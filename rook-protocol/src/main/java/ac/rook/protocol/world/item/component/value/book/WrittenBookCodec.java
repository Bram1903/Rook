/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.book;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.collection.UnreadListCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.StringCodec;

public final class WrittenBookCodec implements Codec<WrittenBookContent> {
    private static final int MAX_TITLE_CHARACTERS = 32;
    private static final int MAX_GENERATION = 3;
    private static final Codec<Filterable<String>> TITLE = new FilterableCodec<>(new StringCodec(MAX_TITLE_CHARACTERS));
    private static final StringCodec AUTHOR = new StringCodec();
    private static final NumberCodec GENERATION = new VarIntCodec();
    private static final NumberCodec FLAG = new BooleanCodec();

    private final UnreadListCodec<Filterable<Text>> pages;

    public WrittenBookCodec(Codec<Text> text) {
        this.pages = new UnreadListCodec<>(new ListCodec<>(new FilterableCodec<>(text)));
    }

    // vanilla fails on a generation past tattered
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TITLE.skip(buffer, index, end);
        at = at < 0 ? -1 : AUTHOR.skip(buffer, at, end);
        int generationAt = at;
        at = at < 0 ? -1 : GENERATION.skip(buffer, at, end);
        if (at < 0) {
            return -1;
        }
        long generation = GENERATION.decode(buffer, generationAt);
        if (generation < 0 || generation > MAX_GENERATION) {
            return -1;
        }
        at = pages.skip(buffer, at, end);
        return at < 0 ? -1 : FLAG.skip(buffer, at, end);
    }

    @Override
    public WrittenBookContent decode(Buffer buffer, int index) {
        int authorAt = TITLE.skip(buffer, index, buffer.length());
        int generationAt = AUTHOR.skip(buffer, authorAt, buffer.length());
        int pagesAt = GENERATION.skip(buffer, generationAt, buffer.length());
        int resolvedAt = pages.skip(buffer, pagesAt, buffer.length());
        return new WrittenBookContent(
                TITLE.decode(buffer, index),
                AUTHOR.decode(buffer, authorAt),
                (int) GENERATION.decode(buffer, generationAt),
                pages.decode(buffer, pagesAt),
                FLAG.decode(buffer, resolvedAt) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, WrittenBookContent value) {
        int at = TITLE.encode(buffer, index, value.title());
        at = AUTHOR.encode(buffer, at, value.author());
        at = GENERATION.encode(buffer, at, value.generation());
        at = pages.encode(buffer, at, value.pages());
        return FLAG.encode(buffer, at, value.resolved() ? 1 : 0);
    }
}
