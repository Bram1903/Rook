/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.event;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.event.RookVerboseAlertEvent;
import ac.rook.api.check.RookCheck;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.check.violation.Violation;
import ac.rook.plugin.api.check.event.PaperCheckEvent;
import ac.rook.plugin.staff.alert.shown.Snapshots;

public final class PaperVerboseAlertEvent extends PaperCheckEvent implements RookVerboseAlertEvent {

    private final CheckAlert alert;

    public PaperVerboseAlertEvent(RookUser user, RookCheck check, Violation violation, CheckAlert alert) {
        super(user, check, violation);
        this.alert = alert;
    }

    @Override
    public RookAlertFeed feed() {
        return RookAlertFeed.VERBOSE;
    }

    @Override
    public int count() {
        return 1;
    }

    @Override
    public RookAlertSnapshot snapshot() {
        return Snapshots.ofVerbose(alert);
    }
}
