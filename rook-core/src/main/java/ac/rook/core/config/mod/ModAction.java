/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.mod;

import ac.rook.core.config.section.ConfigSection;

import java.util.Locale;

public enum ModAction {
    FLAG,
    DISCONNECT,
    SILENT;

    static ModAction read(ConfigSection mod, ModAction fallback) {
        String word = mod.text("action", fallback.word());
        for (ModAction action : values()) {
            if (action.word().equalsIgnoreCase(word)) {
                return action;
            }
        }
        mod.report("action", "expected disconnect, flag or silent");
        return FLAG;
    }

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
