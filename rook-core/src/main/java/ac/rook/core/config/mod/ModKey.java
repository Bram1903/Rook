/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.mod;

public record ModKey(Kind kind, String name) {

    public enum Kind {
        TRANSLATION,
        KEYBIND
    }
}
