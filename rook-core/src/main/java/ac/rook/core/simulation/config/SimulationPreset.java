/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.config;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

@Getter
public enum SimulationPreset {
    STRICT(0.05, true),
    BALANCED(0.1, true),
    LENIENT(0.5, false);

    private final double limit;
    private final boolean flagsKnockbackInstantly;

    SimulationPreset(double limit, boolean flagsKnockbackInstantly) {
        this.limit = limit;
        this.flagsKnockbackInstantly = flagsKnockbackInstantly;
    }

    public static @Nullable SimulationPreset named(String key) {
        for (SimulationPreset preset : values()) {
            if (preset.key().equals(key.toLowerCase(Locale.ROOT))) {
                return preset;
            }
        }
        return null;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
