/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper;

import ac.rook.protocol.nbt.tag.ByteTag;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.DoubleTag;
import ac.rook.protocol.nbt.tag.IntTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;

import java.util.ArrayList;
import java.util.List;

final class ComponentTag {

    private ComponentTag() {}

    static Tag of(Component component) {
        return of(GsonComponentSerializer.gson().serializeToTree(component));
    }

    private static Tag of(JsonElement json) {
        return switch (json) {
            case JsonObject object -> compound(object);
            case JsonArray array -> list(array);
            case JsonPrimitive value when value.isBoolean() -> new ByteTag((byte) (value.getAsBoolean() ? 1 : 0));
            case JsonPrimitive value when value.isNumber() -> number(value.getAsDouble());
            default -> new StringTag(json.getAsString());
        };
    }

    private static Tag number(double value) {
        return value == (int) value ? new IntTag((int) value) : new DoubleTag(value);
    }

    private static CompoundTag compound(JsonObject object) {
        CompoundTag.Builder compound = CompoundTag.builder();
        object.asMap().forEach((name, value) -> compound.put(name, of(value)));
        return compound.build();
    }

    // before 1.21.5 all of a list are of one type
    private static ListTag list(JsonArray array) {
        List<Tag> tags = new ArrayList<>();
        for (JsonElement element : array) {
            Tag tag = of(element);
            tags.add(
                    tag instanceof StringTag
                            ? CompoundTag.builder().put("text", tag).build()
                            : tag);
        }
        return new ListTag(tags);
    }
}
