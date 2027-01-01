/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.punishment;

import lombok.Getter;

public enum PunishmentType {
    COMMAND("Command"),
    WARNING("Warning"),
    MUTE("Mute"),
    KICK("Kick"),
    BAN("Ban");

    @Getter
    private final String displayName;

    PunishmentType(String displayName) {
        this.displayName = displayName;
    }
}
