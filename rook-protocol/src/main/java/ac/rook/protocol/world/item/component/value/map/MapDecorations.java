/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.map;

import ac.rook.protocol.world.map.MapDecorationType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record MapDecorations(Map<String, Entry> decorations) {
    public MapDecorations {
        decorations = Collections.unmodifiableMap(new LinkedHashMap<>(decorations));
    }

    public record Entry(MapDecorationType type, double x, double z, float rotation) {
        public static Entry of(MapDecorationType type, double x, double z, float rotation) {
            return new Entry(type, x, z, rotation);
        }
    }
}
