/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.mitigation.event;

import ac.rook.api.mitigation.RookMitigationRequest;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.api.mitigation.event.RookPluginMitigationEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.Optional;

@Getter
public final class PaperPluginMitigationEvent extends PaperUserEvent implements RookPluginMitigationEvent {

    private final Plugin plugin;
    private final RookMitigationRequest request;

    public PaperPluginMitigationEvent(RookUser user, Plugin plugin, RookMitigationRequest request) {
        super(user);
        this.plugin = plugin;
        this.request = request;
    }

    @Override
    public RookMitigationType type() {
        return request.type();
    }

    @Override
    public double factor() {
        return request.factor();
    }

    @Override
    public Optional<Duration> duration() {
        return type() == RookMitigationType.SETBACK ? Optional.of(Duration.ZERO) : request.duration();
    }
}
