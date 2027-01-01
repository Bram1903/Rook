/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field;

import org.jspecify.annotations.Nullable;

public final class UnwritableField extends IllegalArgumentException {
    private final int field;
    private final @Nullable String name;

    public UnwritableField(int field, @Nullable String name, RuntimeException cause) {
        super(cause.getMessage(), cause);
        this.field = field;
        this.name = name;
    }

    public int field() {
        return field;
    }

    public @Nullable String name() {
        return name;
    }
}
