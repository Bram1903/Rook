/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.exemption;

import ac.rook.api.exemption.RookExemption;
import ac.rook.api.exemption.RookExemptionScope;
import ac.rook.api.exemption.RookExemptionType;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.request.PluginRequester;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

record PaperRookExemption(PlayerAccess access, Exemption exemption, RookExemptionScope scope) implements RookExemption {

    @Override
    public Plugin plugin() {
        return PluginRequester.pluginOf(exemption);
    }

    @Override
    public Set<RookExemptionType> types() {
        return ExemptionKinds.types(exemption.from());
    }

    @Override
    public String reason() {
        return exemption.reason();
    }

    @Override
    public Optional<Duration> remaining() {
        return access.remaining(exemption);
    }

    @Override
    public boolean active() {
        return access.active(exemption);
    }

    @Override
    public boolean end(Plugin plugin) {
        boolean active = active();
        access.change((player, nanos) -> {
            if (exemption.active(nanos) && !plugin.equals(plugin())) {
                player.recording().note("exemption-ended-by", plugin.getName(), nanos);
            }
            player.exemptions().end(exemption, Ending.by(new PluginRequester(plugin)), nanos);
        });
        return active;
    }
}
