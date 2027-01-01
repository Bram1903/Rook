/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.info;

import lombok.Getter;

import java.util.Locale;

@Getter
public enum CheckCategory {
    BLOCK("Block"),
    COMBAT("Combat"),
    CONNECTION("Connection"),
    INVENTORY("Inventory"),
    MOVEMENT("Movement"),
    PACKET("Packet"),
    TIMER("Timer");

    private final String displayName;
    private final String configName;

    CheckCategory(String displayName) {
        this.displayName = displayName;
        this.configName = displayName.toLowerCase(Locale.ROOT);
    }
}
