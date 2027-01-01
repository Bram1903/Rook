/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.punishment.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.punishment.event.RookCheckPunishmentEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.core.check.violation.Violation;
import lombok.Getter;

public final class PaperCheckPunishmentEvent extends PaperPunishmentEvent implements RookCheckPunishmentEvent {

    @Getter
    private final RookCheck check;

    private final Violation violation;

    public PaperCheckPunishmentEvent(
            RookUser user,
            RookCheck check,
            Violation violation,
            CheckAlert alert,
            PunishmentType type,
            String command) {
        super(user, alert, type, command);
        this.check = check;
        this.violation = violation;
    }

    @Override
    public int violations() {
        return violation.level();
    }

    @Override
    public String reason() {
        return violation.reason();
    }

    @Override
    public String details() {
        return violation.details();
    }
}
