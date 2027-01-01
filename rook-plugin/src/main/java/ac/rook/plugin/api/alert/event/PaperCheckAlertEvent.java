/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.event;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.api.alert.event.RookCheckAlertEvent;
import ac.rook.api.check.RookCheck;
import ac.rook.api.user.RookUser;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.check.violation.Violation;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.staff.alert.shown.Snapshots;
import lombok.Getter;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Getter
public final class PaperCheckAlertEvent extends PaperUserEvent implements RookCheckAlertEvent {

    private final String name;
    private final int violations;
    private final int familyViolations;
    private final Map<RookCheck, Integer> flagsByCheck;
    private final RookCheck check;
    private final String reason;
    private final String details;
    private final int count;
    private final RookAlertSnapshot snapshot;

    public PaperCheckAlertEvent(RookUser user, PaperRookChecks checks, Violation violation, CheckAlert alert) {
        super(user);
        FlagGroup group = alert.group();
        this.name = alert.shownCheck();
        this.violations = alert.shownLevel();
        this.familyViolations = group.level();
        this.flagsByCheck = flagsByCheck(checks, group);
        this.check = checks.of(violation.check());
        this.reason = violation.reason();
        this.details = violation.details();
        this.count = group.count();
        this.snapshot = Snapshots.of(alert);
    }

    @Override
    public RookAlertFeed feed() {
        return RookAlertFeed.CHECKS;
    }

    private static Map<RookCheck, Integer> flagsByCheck(PaperRookChecks checks, FlagGroup group) {
        Map<RookCheck, Integer> flags = new LinkedHashMap<>();
        group.flags().forEach(type -> flags.put(checks.of(type.check()), type.count()));
        return Collections.unmodifiableMap(flags);
    }
}
