/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.event;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.event.RookMitigationAlertEvent;
import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.MitigationAlert;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.staff.alert.shown.Snapshots;
import lombok.Getter;

import java.time.Duration;

@Getter
public final class PaperMitigationAlertEvent extends PaperUserEvent implements RookMitigationAlertEvent {

    private final RookCheck check;
    private final RookMitigationType type;
    private final double factor;
    private final Duration duration;
    private final int count;

    private final RookAlertSnapshot snapshot;

    public PaperMitigationAlertEvent(RookUser user, RookCheck check, MitigationAlert alert) {
        super(user);
        this.snapshot = Snapshots.of(alert);
        Mitigation mitigation = alert.mitigation();
        this.check = check;
        this.type = RookMitigationType.valueOf(mitigation.type().name());
        this.factor = mitigation.strength();
        this.duration = mitigation.duration();
        this.count = alert.count();
    }

    @Override
    public RookAlertFeed feed() {
        return RookAlertFeed.MITIGATIONS;
    }
}
