/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external.issuer;

import org.jspecify.annotations.Nullable;

import java.util.Optional;

public record Issuer(String name, boolean player) {

    private static final String UNKNOWN = "(Unknown)"; // the source of a ban entry that was given none

    public static Optional<Issuer> of(@Nullable String name, boolean player) {
        return name == null || name.isBlank() || name.equals(UNKNOWN)
                ? Optional.empty()
                : Optional.of(new Issuer(name, player));
    }
}
