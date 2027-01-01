/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.mitigation.event;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.api.mitigation.event.RookCheckMitigationEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

import java.time.Duration;
import java.util.Optional;

public final class PaperCheckMitigationEvent extends PaperUserEvent implements RookCheckMitigationEvent {

    @Getter
    private final RookCheck check;

    private final Mitigation mitigation;

    public PaperCheckMitigationEvent(RookUser user, RookCheck check, Mitigation mitigation) {
        super(user);
        this.check = check;
        this.mitigation = mitigation;
    }

    @Override
    public RookMitigationType type() {
        return RookMitigationType.valueOf(mitigation.type().name());
    }

    @Override
    public double factor() {
        return mitigation.strength();
    }

    @Override
    public Optional<Duration> duration() {
        return Optional.of(mitigation.duration());
    }
}
