/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.event;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

public enum FieldType {
    NUMBER(1),
    TIME(2),
    DECIMAL(3),
    BOOL(4),
    TEXT(5),
    ENTRIES(6);

    @Getter
    private final int id;

    FieldType(int id) {
        this.id = id;
    }

    public static @Nullable FieldType of(int id) {
        return switch (id) {
            case 1 -> NUMBER;
            case 2 -> TIME;
            case 3 -> DECIMAL;
            case 4 -> BOOL;
            case 5 -> TEXT;
            case 6 -> ENTRIES;
            default -> null;
        };
    }
}
