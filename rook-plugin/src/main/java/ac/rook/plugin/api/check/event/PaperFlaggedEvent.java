/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.event.RookFlaggedEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.violation.Violation;
import lombok.Getter;

@Getter
public final class PaperFlaggedEvent extends PaperCheckEvent implements RookFlaggedEvent {

    private final boolean alerts;

    public PaperFlaggedEvent(RookUser user, RookCheck check, Violation violation, boolean alerts) {
        super(user, check, violation);
        this.alerts = alerts;
    }
}
