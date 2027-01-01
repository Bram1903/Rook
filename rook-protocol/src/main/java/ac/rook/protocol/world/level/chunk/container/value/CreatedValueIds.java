/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container.value;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CreatedValueIds<T> implements ValueIds<T> {
    private final ValueIds<T> release;
    private final int first;
    private final List<T> stored = new ArrayList<>();
    private final Map<T, Integer> places = new HashMap<>();

    public CreatedValueIds(ValueIds<T> release) {
        this.release = release;
        this.first = 1 << release.globalBits();
    }

    @Override
    public @Nullable T byId(int id) {
        int index = id - first;
        if (index < 0) {
            return release.byId(id);
        }
        return index < stored.size() ? stored.get(index) : null;
    }

    @Override
    public int idOf(T value) {
        int id = release.idOf(value);
        if (id >= 0 && value.equals(release.byId(id))) {
            return id;
        }
        Integer known = places.putIfAbsent(value, stored.size());
        if (known != null) {
            return first + known;
        }
        stored.add(value);
        return first + stored.size() - 1;
    }

    @Override
    public T fallback() {
        return release.fallback();
    }

    @Override
    public int globalBits() {
        return release.globalBits();
    }
}
