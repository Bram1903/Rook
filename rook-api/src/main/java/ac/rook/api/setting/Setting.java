/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting;

import ac.rook.api.check.RookCheck;

import java.util.Optional;

record Setting<T>(String name, Optional<RookCheck> check) implements RookSetting<T> {

    @Override
    public String toString() {
        return check.map(of -> name + " of " + of.id()).orElse(name);
    }
}
