/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.event.RookFlagEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.violation.Violation;

public final class PaperFlagEvent extends PaperCheckEvent implements RookFlagEvent {

    public PaperFlagEvent(RookUser user, RookCheck check, Violation violation) {
        super(user, check, violation);
    }
}
