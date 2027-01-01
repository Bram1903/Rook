/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.collection.UnreadListCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.nbt.TagCodecByProtocol;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.book.FilterableCodec;
import ac.rook.protocol.world.item.component.value.book.WritableBookContent;
import ac.rook.protocol.world.item.component.value.book.WrittenBookCodec;
import ac.rook.protocol.world.item.component.value.color.DyeColorCodecs;
import ac.rook.protocol.world.item.component.value.saved.RecipesFormat;
import ac.rook.protocol.world.item.component.value.saved.SavedFormatCodec;
import ac.rook.protocol.world.item.component.value.sign.SignText;
import ac.rook.protocol.world.item.component.value.sign.SignTextCodec;

import java.util.List;

public final class BookComponents implements ComponentGroup {
    private static final int MAX_PAGES = 100;
    private static final int MAX_PAGE_CHARACTERS = 1024;
    private static final RecipesFormat RECIPES = new RecipesFormat();

    private final TextCodecByProtocol text = TextCodecByProtocol.ofItem();
    private final TagCodecByProtocol<Tag> saved = new TagCodecByProtocol<>(Tag.class);

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.WRITABLE_BOOK_CONTENT,
                        new MappedCodec<>(
                                new UnreadListCodec<>(new ListCodec<>(
                                        new FilterableCodec<>(new StringCodec(MAX_PAGE_CHARACTERS)), MAX_PAGES)),
                                WritableBookContent::new,
                                WritableBookContent::pages),
                        null),
                new ComponentCodec<>(
                        DataComponentType.WRITTEN_BOOK_CONTENT,
                        protocol -> new WrittenBookCodec(text.on(protocol)),
                        null),
                new ComponentCodec<>(
                        DataComponentType.RECIPES,
                        protocol -> new SavedFormatCodec<>(saved.on(protocol), RECIPES),
                        null),
                sign(DataComponentType.SIGN_TEXT_FRONT),
                sign(DataComponentType.SIGN_TEXT_BACK));
    }

    private ComponentCodec<SignText> sign(DataComponentType<SignText> type) {
        return new ComponentCodec<>(
                type, protocol -> new SignTextCodec(text.on(protocol), new DyeColorCodecs().whiteForUnknown()), null);
    }
}
