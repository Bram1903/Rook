/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.type;

import ac.rook.core.check.Check;

import java.lang.reflect.Array;
import java.util.Arrays;

public final class TypedChecks<C> {

    private final C[] checks;
    private final int[] indexes;

    @SuppressWarnings("unchecked")
    public TypedChecks(Check[] all, Class<C> type) {
        C[] typed = (C[]) Array.newInstance(type, all.length);
        int[] found = new int[all.length];
        int size = 0;
        for (int index = 0; index < all.length; index++) {
            if (type.isInstance(all[index])) {
                typed[size] = type.cast(all[index]);
                found[size++] = index;
            }
        }

        this.checks = Arrays.copyOf(typed, size);
        this.indexes = Arrays.copyOf(found, size);
    }

    public int size() {
        return checks.length;
    }

    public C check(int at) {
        return checks[at];
    }

    public int index(int at) {
        return indexes[at];
    }
}
