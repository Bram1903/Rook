/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.mitigation.event;

import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.mitigation.RookMitigationEndReason;
import ac.rook.api.mitigation.event.RookMitigationEndEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.api.request.PluginRequester;
import lombok.Getter;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

@Getter
public final class PaperMitigationEndEvent extends PaperUserEvent implements RookMitigationEndEvent {

    private final RookMitigation mitigation;
    private final RookMitigationEndReason reason;
    private final Optional<Plugin> endedBy;

    public PaperMitigationEndEvent(RookUser user, RookMitigation mitigation, Ending end) {
        super(user);
        this.mitigation = mitigation;
        this.reason = RookMitigationEndReason.valueOf(end.reason().name());
        this.endedBy = end.by().map(PluginRequester::plugin);
    }
}
