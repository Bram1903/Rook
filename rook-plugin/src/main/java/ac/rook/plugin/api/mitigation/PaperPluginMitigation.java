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
import ac.rook.core.mitigation.running.RequestedMitigation;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.request.PluginRequester;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.Optional;

record PaperPluginMitigation(PlayerAccess access, RequestedMitigation requested) implements RookMitigation {

    @Override
    public RookMitigationType type() {
        return RookMitigationType.valueOf(requested.type().name());
    }

    @Override
    public double factor() {
        return requested.strength();
    }

    @Override
    public Optional<RookCheck> check() {
        return Optional.empty();
    }

    @Override
    public Optional<Plugin> plugin() {
        return Optional.of(PluginRequester.pluginOf(requested));
    }

    @Override
    public Optional<Duration> remaining() {
        return access.remaining(requested);
    }

    @Override
    public boolean active() {
        return access.active(requested);
    }

    @Override
    public boolean end(Plugin plugin) {
        boolean active = active();
        Ending end = Ending.by(new PluginRequester(plugin));
        access.change((player, nanos) -> player.mitigations().end(requested, end, nanos));
        return active;
    }
}
