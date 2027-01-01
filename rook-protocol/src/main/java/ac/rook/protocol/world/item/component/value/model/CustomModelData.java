/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.model;

import java.util.List;

public record CustomModelData(List<Float> floats, List<Boolean> flags, List<String> strings, List<Integer> colors) {
    public static final CustomModelData EMPTY = new CustomModelData(List.of(), List.of(), List.of(), List.of());

    public CustomModelData {
        floats = List.copyOf(floats);
        flags = List.copyOf(flags);
        strings = List.copyOf(strings);
        colors = List.copyOf(colors);
    }

    public CustomModelData withFloats(List<Float> floats) {
        return new CustomModelData(floats, flags, strings, colors);
    }

    public CustomModelData withFlags(List<Boolean> flags) {
        return new CustomModelData(floats, flags, strings, colors);
    }

    public CustomModelData withStrings(List<String> strings) {
        return new CustomModelData(floats, flags, strings, colors);
    }

    public CustomModelData withColors(List<Integer> colors) {
        return new CustomModelData(floats, flags, strings, colors);
    }
}
