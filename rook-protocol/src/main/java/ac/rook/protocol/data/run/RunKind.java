/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.run;

public enum RunKind {
    NO_VALUE(0),
    RISING(1),
    SAME(2);

    private final int code;

    RunKind(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }

    public static RunKind of(int code) {
        for (RunKind kind : values()) {
            if (kind.code == code) {
                return kind;
            }
        }
        throw new IllegalArgumentException("Unknown run kind " + code);
    }
}
