/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.running;

import ac.rook.core.check.Checks;
import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.mitigation.MitigationStage;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.recorded.EndedMitigation;
import ac.rook.core.mitigation.recorded.StartedMitigation;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.mitigation.recorded.cancel.NotMitigated;
import ac.rook.core.mitigation.setback.CameraReturn;
import ac.rook.core.mitigation.setback.SetbackProcessor;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.request.Ending;
import ac.rook.core.request.Requests;
import ac.rook.protocol.RookProtocol;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class MitigationProcessor {

    private static final Mitigation[] MITIGATIONS = Mitigation.values();
    private static final long NEVER = Long.MIN_VALUE;

    private final RookPlayer player;
    private final CheckRegistry registry;
    private final ConfigHolder config;
    private final MitigationListener listener;
    private final MitigationActions actions;

    @Getter
    private final TimedMitigations timed = new TimedMitigations(this::stillAllowed);

    @Getter
    private final SetbackProcessor setbacks;

    @Getter
    private final CameraReturn cameraReturn;

    private final MenuClose menuClose;

    @Getter
    private final Requests<RequestedMitigation> requested = new Requests<>();

    private final RunningMitigations running;

    private final long[] lastMitigatedAt = new long[MITIGATIONS.length];
    private final boolean[] forPacket = new boolean[MITIGATIONS.length];
    private final long[] startedIn = new long[MitigationType.values().length]; // the server tick of the last start

    @Getter
    private long packetNumber;

    public MitigationProcessor(
            RookPlayer player,
            CheckRegistry registry,
            ConfigHolder config,
            MitigationListener listener,
            MitigationActions actions,
            RookProtocol rookProtocol) {
        this.player = player;
        this.registry = registry;
        this.config = config;
        this.listener = listener;
        this.actions = actions;
        this.setbacks = new SetbackProcessor(player, actions);
        this.cameraReturn = new CameraReturn(player, actions);
        this.menuClose = new MenuClose(player, rookProtocol);
        this.running = new RunningMitigations(player, registry, listener, timed, requested);

        Arrays.fill(lastMitigatedAt, NEVER);
    }

    public void mitigate(Mitigation step) {
        Checks checks = player.checks();
        int check = checks.calling();
        if (check < 0) {
            throw new IllegalStateException("Only a check mitigates, while it is called: " + step);
        }
        long nanos = checks.nanos();
        CheckInfo info = registry.info(check);
        NotMitigated.Reason reason = reason(check, info, nanos);
        if (reason != null) {
            notMitigated(step, info, reason, nanos);
            return;
        }
        boolean mayLast = mayLast(check);
        boolean exempt = player.exemptions().preventsMitigation(info, true, nanos);
        Mitigation mitigation =
                mayLast && !exempt ? step : step.withoutLasting().orElse(null);
        if (mitigation == null) {
            notMitigated(step, info, mayLast ? NotMitigated.Reason.EXEMPT : NotMitigated.Reason.LASTING_OFF, nanos);
            return;
        }
        if (cancelled(info, mitigation, nanos)) {
            return;
        }
        long endNanos = nanos + TimeUnit.MILLISECONDS.toNanos(mitigation.millis());
        StartedMitigation started = new StartedMitigation(
                mitigation, info.configName(), player.violations().flags(), endNanos);
        player.recording().event(StartedMitigation.TYPE, started, nanos);
        if (mitigation == Mitigation.SETBACK) {
            startSetback(info, nanos);
        } else {
            start(mitigation, check, info, nanos);
        }
    }

    public MitigationStage stage(int level) {
        return MitigationStage.of(
                level, config.current().check(player.checks().calling()).lastingMitigationsAt());
    }

    public boolean gradual() {
        return registry.info(player.checks().calling()).defaults().gradualMitigations();
    }

    private boolean mayLast(int check) {
        RookConfig current = config.current();
        return current.violations().lastingMitigations() && current.check(check).lastingMitigations();
    }

    private boolean stillAllowed(Mitigation mitigation, long nanos) {
        int check = timed.startedBy(mitigation);
        CheckConfig startedBy = config.current().check(check);
        return startedBy.enabled()
                && startedBy.mitigate()
                && (!mitigation.lasting() || mayLast(check))
                && !player.exemptions().preventsMitigation(registry.info(check), mitigation.lasting(), nanos);
    }

    private void startSetback(CheckInfo check, long nanos) {
        if (!setbacks.tryStart(nanos)) {
            notMitigated(Mitigation.SETBACK, check, NotMitigated.Reason.NO_PLACE_TO_SET_BACK_TO, nanos);
        }
    }

    private void start(Mitigation mitigation, int check, CheckInfo info, long nanos) {
        lastMitigatedAt[mitigation.ordinal()] = packetNumber;
        if (mitigation.millis() == 0) {
            forPacket[mitigation.ordinal()] = true;
            started(mitigation.type());
            return;
        }
        boolean lasts = timed.active(mitigation, nanos);
        timed.start(mitigation, check, nanos);
        running.started(mitigation);
        if (mitigation.lasting() && !lasts) {
            listener.mitigated(player, info, mitigation);
        }
        started(mitigation.type());
    }

    // the client no longer uses its item and could not send that, so the server ends the use too, without a flag
    public void endItemUse(CheckInfo check) {
        if (mitigates(check, player.checks().nanos())) {
            started(MitigationType.ITEM_USE);
        }
    }

    // the item does nothing then, and the client no longer uses it
    public void releaseCancelled() {
        started(MitigationType.ITEM_USE);
    }

    // the server does its work for it once a tick, however many flags start it
    private void started(MitigationType type) {
        long tick = player.serverTicks().started();
        if (startedIn[type.ordinal()] != tick) {
            startedIn[type.ordinal()] = tick;
            startAtServer(type);
        }
    }

    private void startAtServer(MitigationType type) {
        if (type == MitigationType.INVENTORY_CLICK) {
            menuClose.close();
        } else {
            actions.stop(player.user(), type);
        }
    }

    public boolean mitigates(CheckInfo check, long nanos) {
        return reason(registry.infos().indexOf(check), check, nanos) == null;
    }

    private boolean mitigates() {
        return config.current().violations().mitigate();
    }

    private NotMitigated.@Nullable Reason reason(int check, CheckInfo info, long nanos) {
        CheckConfig flagged = config.current().check(check);
        if (!mitigates() || !flagged.enabled() || !flagged.mitigate()) {
            return NotMitigated.Reason.OFF;
        }
        if (!player.recording().mitigates()) {
            return NotMitigated.Reason.SHIELDED;
        }
        return player.exemptions().preventsMitigation(info, false, nanos) ? NotMitigated.Reason.EXEMPT : null;
    }

    private void notMitigated(Mitigation mitigation, CheckInfo check, NotMitigated.Reason reason, long nanos) {
        int flag = player.violations().flags();
        player.recording()
                .event(NotMitigated.TYPE, new NotMitigated(mitigation, check.configName(), flag, reason), nanos);
    }

    private boolean cancelled(CheckInfo check, Mitigation mitigation, long nanos) {
        return player.recording()
                .cancelled(
                        listener.cancelledBy(player, check, mitigation),
                        "mitigate",
                        mitigation.name(),
                        check.configName(),
                        nanos);
    }

    public void end(Mitigation mitigation, Ending end, long nanos) {
        if (timed.active(mitigation, nanos)) {
            running.end(mitigation, end);
            player.recording().event(EndedMitigation.TYPE, new EndedMitigation(mitigation), nanos);
        }
    }

    public void start(RequestedMitigation mitigation, long nanos) {
        MitigationType type = mitigation.type();
        running.endExpired(nanos);
        requested.start(mitigation, nanos);
        player.recording().event(RequestedMitigation.START, mitigation, nanos);
        if (type == MitigationType.SETBACK) {
            requested.end(mitigation, nanos);
            setbacks.tryStart(nanos);
            return;
        }
        startAtServer(type);
    }

    public void end(RequestedMitigation mitigation, Ending end, long nanos) {
        if (mitigation.active(nanos)) {
            running.endExpired(nanos);
            running.end(mitigation, end, nanos);
            player.recording().event(RequestedMitigation.END, mitigation, nanos);
        }
    }

    public void quit(long nanos) {
        running.endOver(mitigates(), nanos);
        running.quit(nanos);
    }

    public void newPacket() {
        packetNumber++;
        Arrays.fill(forPacket, false);
    }

    public @Nullable CancelReason consume(MitigationType type) {
        CancelReason reason = null;
        for (Mitigation mitigation : MITIGATIONS) {
            if (mitigation.type() == type && forPacket[mitigation.ordinal()]) {
                reason = CancelReason.of(mitigation);
                forPacket[mitigation.ordinal()] = false;
            }
        }
        return reason;
    }

    public @Nullable CancelReason mitigatedSince(MitigationType type, long packetNumber) {
        for (Mitigation mitigation : MITIGATIONS) {
            if (mitigation.type() == type && lastMitigatedAt[mitigation.ordinal()] >= packetNumber) {
                return CancelReason.of(mitigation);
            }
        }
        return null;
    }

    public boolean active(MitigationType type) {
        return active(type, player.checks().nanos());
    }

    public boolean active(Mitigation mitigation, long nanos) {
        return mitigates() && timed.active(mitigation, nanos);
    }

    public boolean active(MitigationType type, long nanos) {
        return reason(type, nanos) != null;
    }

    public @Nullable CancelReason reason(MitigationType type, long nanos) {
        Mitigation active = mitigates() ? timed.active(type, nanos) : null;
        if (active != null) {
            return CancelReason.of(active);
        }
        RequestedMitigation requested = findStrongest(type, nanos);
        return requested != null ? CancelReason.of(requested) : null;
    }

    private @Nullable RequestedMitigation findStrongest(MitigationType type, long nanos) {
        RequestedMitigation strongest = null;
        List<RequestedMitigation> all = requested.all(); // another thread may replace it
        for (int index = 0; index < all.size(); index++) {
            RequestedMitigation mitigation = all.get(index);
            boolean counts = mitigation.type() == type && mitigation.strength() < 1.0 && mitigation.active(nanos);
            if (counts && (strongest == null || mitigation.strength() < strongest.strength())) {
                strongest = mitigation;
            }
        }
        return strongest;
    }

    public void serverTickStart(long nanos) {
        timed.serverTickStart(nanos);
        running.endOver(mitigates(), nanos);
    }

    public boolean activeAtServer(MitigationType type, long nanos) {
        return (mitigates() && timed.activeAtServer(type, nanos)) || requestedStrength(type, nanos) < 1.0;
    }

    public boolean requested(MitigationType type, long nanos) {
        return findStrongest(type, nanos) != null;
    }

    private double requestedStrength(MitigationType type, long nanos) {
        RequestedMitigation strongest = findStrongest(type, nanos);
        return strongest != null ? strongest.strength() : 1.0;
    }

    public double strength(MitigationType type, long nanos) {
        double requestedStrength = requestedStrength(type, nanos);
        return mitigates() ? Math.min(timed.strengthAtServer(type, nanos), requestedStrength) : requestedStrength;
    }
}
