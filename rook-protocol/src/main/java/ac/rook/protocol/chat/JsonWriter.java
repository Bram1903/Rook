/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat;

import ac.rook.protocol.nbt.tag.ByteArrayTag;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.DoubleTag;
import ac.rook.protocol.nbt.tag.FloatTag;
import ac.rook.protocol.nbt.tag.IntArrayTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.LongArrayTag;
import ac.rook.protocol.nbt.tag.NumericTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;

import java.util.List;
import java.util.Objects;

public final class JsonWriter {

    private final StringBuilder json = new StringBuilder();

    public String write(Text text) {
        write(text.tag());
        return json.toString();
    }

    private void write(Tag tag) {
        switch (tag) {
            case StringTag(String value) -> string(value);
            case FloatTag(float value) -> json.append(value);
            case DoubleTag(double value) -> json.append(value);
            case NumericTag number -> json.append(number.longValue());
            case ListTag(List<Tag> tags) -> {
                String separator = "[";
                for (Tag element : tags) {
                    json.append(separator);
                    write(element);
                    separator = ",";
                }
                json.append(']');
            }
            case CompoundTag compound -> {
                String separator = "{";
                for (String name : compound.names()) {
                    json.append(separator);
                    string(name);
                    json.append(':');
                    write(Objects.requireNonNull(compound.get(name)));
                    separator = ",";
                }
                json.append('}');
            }
            case ByteArrayTag _, IntArrayTag _, LongArrayTag _ -> json.append(tag);
        }
    }

    private void string(String value) {
        json.append('"');
        for (char character : value.toCharArray()) {
            if (character < ' ') {
                json.append(String.format("\\u%04x", (int) character));
                continue;
            }
            if (character == '"' || character == '\\') {
                json.append('\\');
            }
            json.append(character);
        }
        json.append('"');
    }
}
