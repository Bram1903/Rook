/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.event;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.event.RookConnectionAlertEvent;
import ac.rook.api.limit.RookLimit;
import ac.rook.api.limit.RookLimitAction;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.staff.alert.shown.Snapshots;
import lombok.Getter;

@Getter
public final class PaperConnectionAlertEvent extends PaperUserEvent implements RookConnectionAlertEvent {

    private final RookLimit limit;
    private final String limitName;
    private final RookLimitAction action;
    private final String actionName;
    private final String details;
    private final int count;

    private final RookAlertSnapshot snapshot;

    public PaperConnectionAlertEvent(RookUser user, ConnectionAlert alert) {
        super(user);
        this.snapshot = Snapshots.of(alert);
        AppliedLimit applied = alert.applied();
        this.limit = RookLimit.valueOf(applied.limit().name());
        this.limitName = applied.limit().displayName();
        this.action = RookLimitAction.valueOf(applied.action().name());
        this.actionName = applied.action().displayName();
        this.details = applied.detail();
        this.count = alert.count();
    }

    @Override
    public RookAlertFeed feed() {
        return RookAlertFeed.CONNECTION;
    }
}
