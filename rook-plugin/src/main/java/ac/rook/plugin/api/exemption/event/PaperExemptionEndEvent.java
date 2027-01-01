/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.exemption.event;

import ac.rook.api.exemption.RookExemption;
import ac.rook.api.exemption.RookExemptionEndReason;
import ac.rook.api.exemption.event.RookExemptionEndEvent;
import ac.rook.api.user.RookUser;
import ac.rook.core.request.Ending;
import ac.rook.plugin.api.event.PaperUserEvent;
import ac.rook.plugin.api.request.PluginRequester;
import lombok.Getter;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

@Getter
public final class PaperExemptionEndEvent extends PaperUserEvent implements RookExemptionEndEvent {

    private final RookExemption exemption;
    private final RookExemptionEndReason reason;
    private final Optional<Plugin> endedBy;

    public PaperExemptionEndEvent(RookUser user, RookExemption exemption, Ending end) {
        super(user);
        this.exemption = exemption;
        this.reason = RookExemptionEndReason.valueOf(end.reason().name());
        this.endedBy = end.by().map(PluginRequester::plugin);
    }
}
