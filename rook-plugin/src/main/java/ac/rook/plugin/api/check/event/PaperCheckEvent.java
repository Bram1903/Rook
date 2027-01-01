/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.check.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.event.RookCheckEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.violation.Violation;
import ac.rook.plugin.api.event.PaperUserEvent;

public abstract class PaperCheckEvent extends PaperUserEvent implements RookCheckEvent {

    private final RookCheck check;
    private final Violation violation;

    protected PaperCheckEvent(RookUser user, RookCheck check, Violation violation) {
        super(user);
        this.check = check;
        this.violation = violation;
    }

    @Override
    public final RookCheck check() {
        return check;
    }

    @Override
    public final int violations() {
        return violation.level();
    }

    @Override
    public final String reason() {
        return violation.reason();
    }

    @Override
    public final String details() {
        return violation.details();
    }
}
