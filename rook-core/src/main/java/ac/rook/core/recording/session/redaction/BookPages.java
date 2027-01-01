/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.book.Filterable;
import ac.rook.protocol.world.item.component.value.book.WritableBookContent;
import ac.rook.protocol.world.item.component.value.book.WrittenBookContent;
import ac.rook.protocol.world.item.component.value.container.BundleContents;
import ac.rook.protocol.world.item.component.value.container.ChargedProjectiles;
import ac.rook.protocol.world.item.component.value.container.ItemContainerContents;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// what a player wrote in a book: nothing reads it, and the server sends it with every stack that holds the book
final class BookPages {

    // a book and quill with no page has the contents of a new one, which is no component of its own
    private static final WritableBookContent BLANK = new WritableBookContent(List.of(new Filterable<>("", null)));

    private static final Set<String> BOOKS =
            Set.of("minecraft:written_book_content", "minecraft:writable_book_content");
    private static final String PAGES = "pages";
    // in the name of every component of BOOKS, as a tag writes it
    static final byte[] NAME_PART = "book_content".getBytes(StandardCharsets.US_ASCII);

    private BookPages() {}

    static boolean in(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        WrittenBookContent written = stack.get(DataComponentType.WRITTEN_BOOK_CONTENT);
        WritableBookContent writable = stack.get(DataComponentType.WRITABLE_BOOK_CONTENT);
        return written != null && !written.pages().isEmpty()
                || writable != null && written(writable)
                || in(inside(stack));
    }

    // by size first: comparing the pages reads them all
    private static boolean written(WritableBookContent book) {
        int pages = book.pages().size();
        return pages > 1 || pages == 1 && !book.equals(BLANK);
    }

    static boolean in(List<ItemStack> stacks) {
        for (int index = 0; index < stacks.size(); index++) {
            if (in(stacks.get(index))) {
                return true;
            }
        }
        return false;
    }

    static ItemStack without(ItemStack stack) {
        if (!in(stack)) {
            return stack;
        }
        ItemStack kept = stack;
        WrittenBookContent written = stack.get(DataComponentType.WRITTEN_BOOK_CONTENT);
        if (written != null) {
            kept = kept.with(
                    DataComponentType.WRITTEN_BOOK_CONTENT,
                    new WrittenBookContent(
                            written.title(), written.author(), written.generation(), List.of(), written.resolved()));
        }
        if (stack.has(DataComponentType.WRITABLE_BOOK_CONTENT)) {
            kept = kept.with(DataComponentType.WRITABLE_BOOK_CONTENT, BLANK);
        }
        if (stack.has(DataComponentType.CONTAINER)) {
            kept = kept.with(DataComponentType.CONTAINER, new ItemContainerContents(without(inside(stack))));
        } else if (stack.has(DataComponentType.BUNDLE_CONTENTS)) {
            kept = kept.with(DataComponentType.BUNDLE_CONTENTS, new BundleContents(without(inside(stack))));
        } else if (stack.has(DataComponentType.CHARGED_PROJECTILES)) {
            kept = kept.with(DataComponentType.CHARGED_PROJECTILES, new ChargedProjectiles(without(inside(stack))));
        }
        return kept;
    }

    static List<ItemStack> without(List<ItemStack> stacks) {
        List<ItemStack> kept = new ArrayList<>(stacks.size());
        for (int index = 0; index < stacks.size(); index++) {
            kept.add(without(stacks.get(index)));
        }
        return kept;
    }

    // of the one holder a stack has
    private static List<ItemStack> inside(ItemStack stack) {
        ItemContainerContents container = stack.get(DataComponentType.CONTAINER);
        if (container != null) {
            return container.items();
        }
        BundleContents bundle = stack.get(DataComponentType.BUNDLE_CONTENTS);
        if (bundle != null) {
            return bundle.items();
        }
        ChargedProjectiles charged = stack.get(DataComponentType.CHARGED_PROJECTILES);
        return charged != null ? charged.items() : List.of();
    }

    static boolean in(CompoundTag tag) {
        for (String name : tag.names()) {
            Tag entry = tag.get(name);
            if (BOOKS.contains(name) && entry instanceof CompoundTag book ? hasPages(book) : in(entry)) {
                return true;
            }
        }
        return false;
    }

    static CompoundTag without(CompoundTag tag) {
        CompoundTag.Builder kept = CompoundTag.builder();
        for (String name : tag.names()) {
            Tag entry = tag.get(name);
            boolean book = BOOKS.contains(name) && entry instanceof CompoundTag;
            kept.put(name, book ? withoutPages((CompoundTag) entry) : without(entry));
        }
        return kept.build();
    }

    private static boolean in(@Nullable Tag tag) {
        if (tag instanceof CompoundTag compound) {
            return in(compound);
        }
        if (tag instanceof ListTag(List<Tag> tags)) {
            for (Tag element : tags) {
                if (in(element)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Tag without(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            return without(compound);
        }
        if (!(tag instanceof ListTag(List<Tag> tags))) {
            return tag;
        }
        List<Tag> kept = new ArrayList<>(tags.size());
        for (Tag element : tags) {
            kept.add(without(element));
        }
        return new ListTag(kept);
    }

    private static boolean hasPages(CompoundTag book) {
        ListTag pages = book.list(PAGES);
        return pages != null && !pages.tags().isEmpty();
    }

    private static CompoundTag withoutPages(CompoundTag book) {
        return CompoundTag.builder()
                .putAll(book)
                .put(PAGES, new ListTag(List.of()))
                .build();
    }
}
