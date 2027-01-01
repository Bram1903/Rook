/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.info;

import org.jspecify.annotations.Nullable;

import java.util.Locale;

public record CheckName(String family, @Nullable String type) {

    public static final String TYPES = "types";

    public String displayName() {
        return type == null ? family : family + " (" + type + ")";
    }

    public String familyKey() {
        return key(family);
    }

    public @Nullable String typeKey() {
        return type == null ? null : key(type);
    }

    public String configName() {
        return type == null ? familyKey() : familyKey() + "." + typeKey();
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT).replace(' ', '-');
    }
}
