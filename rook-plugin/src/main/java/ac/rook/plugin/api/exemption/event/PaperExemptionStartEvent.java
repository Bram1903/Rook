/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.exemption.event;

import ac.rook.api.exemption.RookExemption;
import ac.rook.api.exemption.event.RookExemptionStartEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

@Getter
public final class PaperExemptionStartEvent extends PaperUserEvent implements RookExemptionStartEvent {

    private final RookExemption exemption;

    public PaperExemptionStartEvent(RookUser user, RookExemption exemption) {
        super(user);
        this.exemption = exemption;
    }
}
