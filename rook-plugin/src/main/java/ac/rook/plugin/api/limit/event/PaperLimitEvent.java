/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.limit.event;

import ac.rook.api.limit.RookLimit;
import ac.rook.api.limit.RookLimitAction;
import ac.rook.api.limit.event.RookLimitEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.plugin.api.event.PaperUserEvent;

public final class PaperLimitEvent extends PaperUserEvent implements RookLimitEvent {

    private final AppliedLimit applied;

    public PaperLimitEvent(RookUser user, AppliedLimit applied) {
        super(user);
        this.applied = applied;
    }

    @Override
    public RookLimit limit() {
        return RookLimit.valueOf(applied.limit().name());
    }

    @Override
    public RookLimitAction action() {
        return RookLimitAction.valueOf(applied.action().name());
    }

    @Override
    public String details() {
        return applied.detail();
    }
}
