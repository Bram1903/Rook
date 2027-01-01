/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.registry;

import ac.rook.core.check.Check;
import ac.rook.core.check.info.CheckInfo;

import java.util.List;
import java.util.function.Supplier;

public record RegisteredCheck(List<CheckInfo> infos, Supplier<? extends Check> factory) {

    public RegisteredCheck {
        infos = List.copyOf(infos);
        if (infos.isEmpty()) {
            throw new IllegalArgumentException("A check is registered with at least one name");
        }
    }

    public RegisteredCheck(CheckInfo info, Supplier<? extends Check> factory) {
        this(List.of(info), factory);
    }
}
