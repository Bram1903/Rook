/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.violation;

import ac.rook.api.check.RookCheck;
import ac.rook.api.user.RookDisconnectReason;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.check.violation.FlagGroup;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.check.event.PaperFlagEvent;
import ac.rook.plugin.api.check.event.PaperFlaggedEvent;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.exemption.event.PaperExemptionEndEvent;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.api.user.event.PaperModEvent;
import ac.rook.plugin.api.user.event.PaperSensitivityEvent;
import ac.rook.plugin.punishment.ModDisconnect;
import ac.rook.plugin.punishment.PunishmentProcessor;
import ac.rook.plugin.staff.alert.AlertProcessor;

import java.util.Optional;
import java.util.OptionalDouble;

public final class PaperViolationListener implements ViolationListener {

    private final PaperRookChecks checks;
    private final PaperRookUsers users;
    private final EventListeners<PaperFlagEvent> flags;
    private final EventListeners<PaperFlaggedEvent> flagged;
    private final EventListeners<PaperModEvent> mods;
    private final EventListeners<PaperSensitivityEvent> sensitivities;
    private final EventListeners<PaperExemptionEndEvent> exemptionEnds;
    private final AlertProcessor alerts;
    private final PunishmentProcessor punishments;
    private final ModDisconnect modDisconnect;
    private final MarlowNotice marlowNotice;

    public PaperViolationListener(
            PaperRookEvents events,
            PaperRookChecks checks,
            PaperRookUsers users,
            AlertProcessor alerts,
            PunishmentProcessor punishments,
            ModDisconnect modDisconnect,
            MarlowNotice marlowNotice) {
        this.checks = checks;
        this.users = users;
        this.flags = events.listeners(PaperFlagEvent.class);
        this.flagged = events.listeners(PaperFlaggedEvent.class);
        this.mods = events.listeners(PaperModEvent.class);
        this.sensitivities = events.listeners(PaperSensitivityEvent.class);
        this.exemptionEnds = events.listeners(PaperExemptionEndEvent.class);
        this.alerts = alerts;
        this.punishments = punishments;
        this.modDisconnect = modDisconnect;
        this.marlowNotice = marlowNotice;
    }

    @Override
    public Optional<String> cancelledBy(RookPlayer player, Violation violation) {
        if (flags.empty()) {
            return Optional.empty();
        }
        return flags.cancelledBy(new PaperFlagEvent(users.of(player), checks.of(violation.check()), violation));
    }

    @Override
    public void flag(RookPlayer player, Violation violation, boolean alerts) {
        if (!flagged.empty()) {
            RookCheck check = checks.of(violation.check());
            flagged.call(new PaperFlaggedEvent(users.of(player), check, violation, alerts));
        }
        this.alerts.flag(() -> users.of(player), player, violation);
    }

    @Override
    public void alert(RookPlayer player, Violation violation, FlagGroup flags) {
        alerts.alert(users.of(player), player, violation, flags);
    }

    @Override
    public Optional<String> cancelledBy(RookPlayer player, ListedMod mod) {
        return mods.empty() ? Optional.empty() : mods.cancelledBy(new PaperModEvent(users.of(player), mod.name()));
    }

    @Override
    public void sensitivity(RookPlayer player, OptionalDouble before, double now) {
        if (!sensitivities.empty()) {
            sensitivities.call(new PaperSensitivityEvent(users.of(player), before, now));
        }
    }

    @Override
    public void disconnect(RookPlayer player, ListedMod mod) {
        users.disconnected(player, RookDisconnectReason.MOD, mod.name());
        modDisconnect.disconnect(player, mod);
    }

    @Override
    public Optional<String> clearCancelledBy(RookPlayer player) {
        return PaperRookUsers.violations(users.of(player)).clearCancelledBy();
    }

    @Override
    public void exemptionEnded(RookPlayer player, Exemption exemption, Ending end) {
        RookUser user = users.of(player);
        if (PaperRookUsers.exemptions(user).forget(exemption) && !exemptionEnds.empty()) {
            exemptionEnds.call(new PaperExemptionEndEvent(
                    user, PaperRookUsers.exemptions(user).of(exemption), end));
        }
    }

    @Override
    public void marlowOutdated(RookPlayer player) {
        marlowNotice.send(player);
    }

    @Override
    public boolean punish(RookPlayer player, Violation violation, PunishmentCommand command) {
        return punishments.punish(player, users.of(player), violation, command);
    }
}
