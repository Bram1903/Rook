/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat;

import ac.rook.protocol.nbt.tag.ByteTag;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record Text(Tag tag) {

    private static final String TEXT = "text";
    private static final String TRANSLATE = "translate";
    private static final String KEYBIND = "keybind";
    private static final String CHILDREN = "extra";

    public static Text literal(String text) {
        return new Text(new StringTag(text));
    }

    public static Text translatable(String key, Text... arguments) {
        CompoundTag.Builder text = CompoundTag.builder().put(TRANSLATE, new StringTag(key));
        if (arguments.length > 0) {
            text.put("with", new ListTag(Stream.of(arguments).map(Text::tag).toList()));
        }
        return new Text(text.build());
    }

    public static Text keybind(String name) {
        return new Text(CompoundTag.builder().put(KEYBIND, new StringTag(name)).build());
    }

    public Text withFallback(String fallback) {
        return with("fallback", new StringTag(fallback));
    }

    public Text withItalic(boolean italic) {
        return with("italic", new ByteTag((byte) (italic ? 1 : 0)));
    }

    public Text append(Text child) {
        List<Tag> children = new ArrayList<>(childTags());
        children.add(child.tag);
        return with(CHILDREN, new ListTag(children));
    }

    public @Nullable String translationKey() {
        return tag instanceof CompoundTag compound ? compound.string(TRANSLATE) : null;
    }

    public @Nullable String keybind() {
        return tag instanceof CompoundTag compound ? compound.string(KEYBIND) : null;
    }

    public List<Text> children() {
        return childTags().stream().map(Text::new).toList();
    }

    public String plain() {
        return switch (tag) {
            case StringTag(String text) -> text;
            case ListTag(List<Tag> parts) -> plain(parts);
            case CompoundTag compound -> {
                String text = compound.string(TEXT);
                String shown = text != null ? text : compound.string(TRANSLATE);
                yield (shown != null ? shown : "") + plain(childTags());
            }
            default -> "";
        };
    }

    private static String plain(List<Tag> parts) {
        return parts.stream().map(part -> new Text(part).plain()).collect(Collectors.joining());
    }

    private List<Tag> childTags() {
        ListTag children = tag instanceof CompoundTag compound ? compound.list(CHILDREN) : null;
        return children == null ? List.of() : children.tags();
    }

    private Text with(String name, Tag value) {
        CompoundTag.Builder text = CompoundTag.builder();
        if (tag instanceof CompoundTag compound) {
            text.putAll(compound);
        } else {
            text.put(TEXT, tag);
        }
        return new Text(text.put(name, value).build());
    }
}
