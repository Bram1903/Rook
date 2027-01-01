/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.mitigation;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.mitigation.RookMitigationRequest;
import ac.rook.api.mitigation.RookMitigations;
import ac.rook.api.user.RookUser;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.running.MitigationProcessor;
import ac.rook.core.mitigation.running.RequestedMitigation;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.mitigation.event.PaperPluginMitigationEvent;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.request.PluginRequester;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PaperRookMitigations implements RookMitigations {

    private static final Mitigation[] CHECK_MITIGATIONS = Mitigation.values();

    private final RookUser user;
    private final PlayerAccess access;
    private final PaperRookChecks checks;
    private final EventListeners<PaperPluginMitigationEvent> events;

    public PaperRookMitigations(
            RookUser user,
            PlayerAccess access,
            PaperRookChecks checks,
            EventListeners<PaperPluginMitigationEvent> events) {
        this.user = user;
        this.access = access;
        this.checks = checks;
        this.events = events;
    }

    @Override
    public Optional<RookMitigation> start(Plugin plugin, RookMitigationRequest request) {
        Registrations.requireEnabled(plugin);
        if (access.player().disconnected() || cancelled(plugin, request)) {
            return Optional.empty();
        }
        RequestedMitigation requested = new RequestedMitigation(
                new PluginRequester(plugin),
                request.reason(),
                request.duration().orElse(null),
                MitigationType.valueOf(request.type().name()),
                request.factor());
        access.change((player, nanos) -> player.mitigations().start(requested, nanos));
        return Optional.of(of(requested));
    }

    @Override
    public List<RookMitigation> active() {
        if (access.player().disconnected()) {
            return List.of();
        }
        MitigationProcessor mitigations = access.player().mitigations();
        long nanos = access.nanos();
        List<RookMitigation> active = new ArrayList<>();
        for (Mitigation mitigation : CHECK_MITIGATIONS) {
            if (mitigations.active(mitigation, nanos)) {
                int check = mitigations.timed().startedBy(mitigation);
                active.add(of(mitigation, checks.at(check)));
            }
        }
        for (RequestedMitigation requested : mitigations.requested().active(nanos)) {
            active.add(of(requested));
        }
        return List.copyOf(active);
    }

    public RookMitigation of(Mitigation mitigation, RookCheck startedBy) {
        return new PaperCheckMitigation(access, mitigation, startedBy);
    }

    public RookMitigation of(RequestedMitigation requested) {
        return new PaperPluginMitigation(access, requested);
    }

    public void pluginDisabled(Plugin plugin) {
        access.change((player, nanos) -> {
            for (RequestedMitigation requested :
                    player.mitigations().requested().active(nanos)) {
                if (PluginRequester.pluginOf(requested).equals(plugin)) {
                    player.mitigations().end(requested, Ending.PLUGIN_DISABLED, nanos);
                }
            }
        });
    }

    private boolean cancelled(Plugin plugin, RookMitigationRequest request) {
        return !events.empty() && events.call(new PaperPluginMitigationEvent(user, plugin, request));
    }
}
