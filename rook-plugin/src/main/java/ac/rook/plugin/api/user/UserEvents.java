/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.user;

import ac.rook.plugin.api.check.event.PaperViolationChangeEvent;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.exemption.event.PaperExemptionStartEvent;
import ac.rook.plugin.api.mitigation.event.PaperPluginMitigationEvent;

// what a plugin does to a player and another may cancel
record UserEvents(
        EventListeners<PaperPluginMitigationEvent> mitigations,
        EventListeners<PaperExemptionStartEvent> exemptions,
        EventListeners<PaperViolationChangeEvent> violations) {

    static UserEvents of(PaperRookEvents events) {
        return new UserEvents(
                events.listeners(PaperPluginMitigationEvent.class),
                events.listeners(PaperExemptionStartEvent.class),
                events.listeners(PaperViolationChangeEvent.class));
    }
}
