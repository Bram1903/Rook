/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.map;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.DoubleTag;
import ac.rook.protocol.nbt.tag.FloatTag;
import ac.rook.protocol.nbt.tag.NumericTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.world.item.component.value.saved.SavedFormat;
import ac.rook.protocol.world.map.MapDecorationType;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MapDecorationsFormat implements SavedFormat<MapDecorations> {
    private static final String TYPE = "type";
    private static final String X = "x";
    private static final String Z = "z";
    private static final String ROTATION = "rotation";

    private final Registry<MapDecorationType> types;

    public MapDecorationsFormat(Registry<MapDecorationType> types) {
        this.types = types;
    }

    @Override
    public @Nullable MapDecorations read(@Nullable Tag tag) {
        return tag instanceof CompoundTag compound ? decorations(compound) : null;
    }

    private @Nullable MapDecorations decorations(CompoundTag tag) {
        Map<String, MapDecorations.Entry> entries = new LinkedHashMap<>();
        for (String key : tag.names()) {
            MapDecorations.Entry entry = tag.get(key) instanceof CompoundTag mark ? entry(mark) : null;
            if (entry == null) {
                return null;
            }
            entries.put(key, entry);
        }
        return new MapDecorations(entries);
    }

    private MapDecorations.@Nullable Entry entry(CompoundTag mark) {
        String name = mark.string(TYPE);
        MapDecorationType type = name == null ? null : new MapDecorationType(Identifier.parse(name));
        NumericTag x = mark.number(X);
        NumericTag z = mark.number(Z);
        NumericTag rotation = mark.number(ROTATION);
        if (type == null || !types.contains(type) || x == null || z == null || rotation == null) {
            return null;
        }
        return MapDecorations.Entry.of(type, x.doubleValue(), z.doubleValue(), (float) rotation.doubleValue());
    }

    @Override
    public Tag write(MapDecorations value) {
        CompoundTag.Builder marks = CompoundTag.builder();
        for (Map.Entry<String, MapDecorations.Entry> entry : value.decorations().entrySet()) {
            MapDecorations.Entry mark = entry.getValue();
            Tag written = CompoundTag.builder()
                    .put(TYPE, new StringTag(mark.type().identifier().toString()))
                    .put(X, new DoubleTag(mark.x()))
                    .put(Z, new DoubleTag(mark.z()))
                    .put(ROTATION, new FloatTag(mark.rotation()))
                    .build();
            marks.put(entry.getKey(), written);
        }
        return marks.build();
    }
}
