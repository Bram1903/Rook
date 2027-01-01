/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import ac.rook.core.config.section.ConfigSection;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public enum AlertKind {
    CHECKS,
    VERBOSE,
    MITIGATIONS,
    CONNECTION,
    TEST;

    static Set<AlertKind> read(ConfigSection alerts, String key, Set<AlertKind> fallback) {
        List<String> defaults = new ArrayList<>();
        fallback.forEach(kind -> defaults.add(kind.word()));
        Set<AlertKind> kinds = EnumSet.noneOf(AlertKind.class);
        for (String word : alerts.list(key, "alerts", defaults)) {
            AlertKind kind = of(word);
            if (kind == null) {
                alerts.report(key, "unknown alert type " + word);
            } else {
                kinds.add(kind);
            }
        }
        return kinds;
    }

    private static @Nullable AlertKind of(String word) {
        for (AlertKind kind : values()) {
            if (kind.word().equals(word)) {
                return kind;
            }
        }
        return null;
    }

    private String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
