/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.punishment.event;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.punishment.event.RookExternalPunishmentEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.punishment.external.ExternalPunishment;
import ac.rook.plugin.punishment.external.issuer.Issuer;

import java.time.Duration;
import java.util.Optional;

public final class PaperExternalPunishmentEvent extends PaperUserEvent implements RookExternalPunishmentEvent {

    private final ExternalPunishment punishment;

    public PaperExternalPunishmentEvent(RookUser user, ExternalPunishment punishment) {
        super(user);
        this.punishment = punishment;
    }

    @Override
    public String source() {
        return punishment.source();
    }

    @Override
    public RookPunishmentType type() {
        return punishment.type();
    }

    @Override
    public String reason() {
        return punishment.reason();
    }

    @Override
    public Optional<String> issuedBy() {
        return punishment.by().map(Issuer::name);
    }

    @Override
    public Optional<Duration> duration() {
        return punishment.duration();
    }
}
