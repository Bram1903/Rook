/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container.value;

import org.jspecify.annotations.Nullable;

public interface ValueIds<T> {

    @Nullable
    T byId(int id);

    int idOf(T value);

    T fallback();

    // what a copy from another release has in its place
    default T copyOf(T value) {
        return value;
    }

    int globalBits();
}
