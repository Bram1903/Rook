/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation;

import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.user.RookDisconnectReason;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.mitigation.limit.AppliedLimit;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.running.RequestedMitigation;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.limit.event.PaperConnectionResumeEvent;
import ac.rook.plugin.api.limit.event.PaperLimitEvent;
import ac.rook.plugin.api.mitigation.event.PaperCheckMitigationEvent;
import ac.rook.plugin.api.mitigation.event.PaperMitigationEndEvent;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.staff.alert.AlertProcessor;

import java.util.Optional;

public final class PaperMitigationListener implements MitigationListener {

    private final PaperRookChecks checks;
    private final PaperRookUsers users;
    private final AlertProcessor alerts;
    private final EventListeners<PaperCheckMitigationEvent> mitigations;
    private final EventListeners<PaperMitigationEndEvent> ends;
    private final EventListeners<PaperLimitEvent> limits;
    private final EventListeners<PaperConnectionResumeEvent> resumes;

    public PaperMitigationListener(
            PaperRookEvents events, PaperRookChecks checks, PaperRookUsers users, AlertProcessor alerts) {
        this.checks = checks;
        this.users = users;
        this.alerts = alerts;
        this.mitigations = events.listeners(PaperCheckMitigationEvent.class);
        this.ends = events.listeners(PaperMitigationEndEvent.class);
        this.limits = events.listeners(PaperLimitEvent.class);
        this.resumes = events.listeners(PaperConnectionResumeEvent.class);
    }

    @Override
    public Optional<String> cancelledBy(RookPlayer player, CheckInfo check, Mitigation mitigation) {
        if (mitigations.empty()) {
            return Optional.empty();
        }
        return mitigations.cancelledBy(new PaperCheckMitigationEvent(users.of(player), checks.of(check), mitigation));
    }

    @Override
    public Optional<String> cancelledBy(RookPlayer player, AppliedLimit applied) {
        if (limits.empty()) {
            return Optional.empty();
        }
        return limits.cancelledBy(new PaperLimitEvent(users.of(player), applied));
    }

    @Override
    public void mitigated(RookPlayer player, CheckInfo check, Mitigation mitigation) {
        alerts.alert(users.of(player), player, check, mitigation);
    }

    @Override
    public void ended(RookPlayer player, CheckInfo check, Mitigation mitigation, Ending end) {
        if (!ends.empty()) {
            RookUser user = users.of(player);
            RookMitigation ended = PaperRookUsers.mitigations(user).of(mitigation, checks.of(check));
            ends.call(new PaperMitigationEndEvent(user, ended, end));
        }
    }

    @Override
    public void ended(RookPlayer player, RequestedMitigation mitigation, Ending end) {
        if (!ends.empty()) {
            RookUser user = users.of(player);
            RookMitigation ended = PaperRookUsers.mitigations(user).of(mitigation);
            ends.call(new PaperMitigationEndEvent(user, ended, end));
        }
    }

    @Override
    public void resumed(RookPlayer player) {
        if (!resumes.empty()) {
            resumes.call(new PaperConnectionResumeEvent(users.of(player)));
        }
    }

    @Override
    public void limited(RookPlayer player, AppliedLimit applied) {
        alerts.alert(users.of(player), applied);
        if (applied.action() == LimitAction.DISCONNECT) {
            users.disconnected(player, reason(applied.limit()), applied.detail());
        }
    }

    private static RookDisconnectReason reason(Limit limit) {
        return switch (limit) {
            case RESPONSE_TIMEOUT -> RookDisconnectReason.RESPONSE_TIMEOUT;
            case OUT_OF_ORDER -> RookDisconnectReason.OUT_OF_ORDER;
            case FLAGS -> RookDisconnectReason.FLAGS;
            case CANCELLED_PACKETS -> RookDisconnectReason.CANCELLED_PACKETS;
            case UNHANDLED_PACKET -> RookDisconnectReason.UNHANDLED_PACKET;
            case LAG_SPIKE,
                    LAG_COMPENSATION,
                    SERVER_REACH,
                    WALL_HIT,
                    GHOST_PLACEMENT,
                    SLOT_DESYNC,
                    GHOST_BLOCK,
                    GLIDE_DESYNC,
                    LOADING_PUSH,
                    UNLOADED_CHUNK,
                    DELAYED_KNOCKBACK,
                    DELAYED_UPDATE,
                    PAUSED_CONNECTION,
                    BLINK,
                    CLICKS -> throw new IllegalArgumentException("No disconnect for " + limit);
        };
    }
}
