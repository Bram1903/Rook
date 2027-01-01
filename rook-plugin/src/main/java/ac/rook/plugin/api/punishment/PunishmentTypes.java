/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.punishment;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.core.check.punishment.PunishmentType;

public final class PunishmentTypes {

    private PunishmentTypes() {}

    public static RookPunishmentType of(PunishmentType type) {
        return type == PunishmentType.COMMAND ? RookPunishmentType.OTHER : RookPunishmentType.valueOf(type.name());
    }
}
