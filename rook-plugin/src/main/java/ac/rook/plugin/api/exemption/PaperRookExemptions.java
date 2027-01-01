/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.exemption;

import ac.rook.api.check.RookCheckCategory;
import ac.rook.api.exemption.RookExemption;
import ac.rook.api.exemption.RookExemptionRequest;
import ac.rook.api.exemption.RookExemptionScope;
import ac.rook.api.exemption.RookExemptions;
import ac.rook.api.limit.RookLimit;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.exemption.event.PaperExemptionStartEvent;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.request.PluginRequester;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PaperRookExemptions implements RookExemptions {

    private final RookUser user;
    private final PlayerAccess access;
    private final PaperRookChecks checks;
    private final EventListeners<PaperExemptionStartEvent> starts;
    private final Set<Exemption> announced = ConcurrentHashMap.newKeySet();

    public PaperRookExemptions(
            RookUser user,
            PlayerAccess access,
            PaperRookChecks checks,
            EventListeners<PaperExemptionStartEvent> starts) {
        this.user = user;
        this.starts = starts;
        this.access = access;
        this.checks = checks;
    }

    @Override
    public Optional<RookExemption> start(Plugin plugin, RookExemptionRequest request) {
        Registrations.requireEnabled(plugin);
        Exemption exemption = new Exemption(
                new PluginRequester(plugin),
                request.reason(),
                request.duration().orElse(null),
                scope(request.scope()),
                ExemptionKinds.exempt(request.types()));
        if (access.player().disconnected() || !announce(exemption)) {
            return Optional.empty();
        }
        access.change((player, nanos) -> player.exemptions().start(exemption, nanos));
        return Optional.of(new PaperRookExemption(access, exemption, request.scope()));
    }

    @Override
    public List<RookExemption> active() {
        if (access.player().disconnected()) {
            return List.of();
        }
        return access.player().exemptions().active(access.nanos()).stream()
                .map(this::of)
                .toList();
    }

    // false where another plugin cancelled it
    public boolean announce(Exemption exemption) {
        if (!starts.empty() && starts.call(new PaperExemptionStartEvent(user, of(exemption)))) {
            exemption.end();
            return false;
        }
        announced.add(exemption);
        return true;
    }

    // whether its start was announced, which that of a replay is not
    public boolean forget(Exemption exemption) {
        return announced.remove(exemption);
    }

    public RookExemption of(Exemption exemption) {
        return new PaperRookExemption(access, exemption, scope(exemption.scope()));
    }

    public void pluginDisabled(Plugin plugin) {
        access.change((player, nanos) -> {
            for (Exemption exemption : player.exemptions().active(nanos)) {
                if (PluginRequester.pluginOf(exemption).equals(plugin)) {
                    player.exemptions().end(exemption, Ending.PLUGIN_DISABLED, nanos);
                }
            }
        });
    }

    private static ExemptionScope scope(RookExemptionScope scope) {
        if (scope.ofLimits()) {
            return scope.limit()
                    .map(limit -> ExemptionScope.of(Limit.valueOf(limit.name())))
                    .orElse(ExemptionScope.EVERY_LIMIT);
        }
        return scope.check()
                .map(check -> ExemptionScope.of(check.id()))
                .or(() -> scope.category().map(category -> ExemptionScope.of(CheckCategory.valueOf(category.name()))))
                .orElse(ExemptionScope.EVERY_CHECK);
    }

    private RookExemptionScope scope(ExemptionScope scope) {
        if (scope.limit() != null) {
            return RookExemptionScope.limit(RookLimit.valueOf(scope.limit().name()));
        }
        if (scope.limits()) {
            return RookExemptionScope.everyLimit();
        }
        if (scope.check() != null) {
            return RookExemptionScope.check(checks.byId(scope.check()).orElseThrow());
        }
        return scope.category() == null
                ? RookExemptionScope.everyCheck()
                : RookExemptionScope.category(
                        RookCheckCategory.valueOf(scope.category().name()));
    }
}
