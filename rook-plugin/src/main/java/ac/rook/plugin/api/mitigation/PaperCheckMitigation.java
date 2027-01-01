/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.mitigation;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.request.PluginRequester;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.Optional;

record PaperCheckMitigation(PlayerAccess access, Mitigation mitigation, RookCheck startedBy) implements RookMitigation {

    @Override
    public RookMitigationType type() {
        return RookMitigationType.valueOf(mitigation.type().name());
    }

    @Override
    public double factor() {
        return mitigation.strength();
    }

    @Override
    public Optional<RookCheck> check() {
        return Optional.of(startedBy);
    }

    @Override
    public Optional<Plugin> plugin() {
        return Optional.empty();
    }

    @Override
    public Optional<Duration> remaining() {
        if (!active()) {
            return Optional.of(Duration.ZERO);
        }
        long nanos = access.player().mitigations().timed().remainingNanos(mitigation, access.nanos());
        return Optional.of(Duration.ofNanos(nanos));
    }

    @Override
    public boolean active() {
        return !access.player().disconnected() && access.player().mitigations().active(mitigation, access.nanos());
    }

    @Override
    public boolean end(Plugin plugin) {
        boolean active = active();
        Ending end = Ending.by(new PluginRequester(plugin));
        access.change((player, nanos) -> player.mitigations().end(mitigation, end, nanos));
        return active;
    }
}
