/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.number;

import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record ResolvableFloat(
        @Nullable Float value, @Nullable Identifier key) {
    public static ResolvableFloat of(float value) {
        return new ResolvableFloat(value, null);
    }

    public static ResolvableFloat of(Identifier key) {
        return new ResolvableFloat(null, Objects.requireNonNull(key));
    }
}
