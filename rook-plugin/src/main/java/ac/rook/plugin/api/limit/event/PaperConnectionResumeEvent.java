/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.limit.event;

import ac.rook.api.limit.event.RookConnectionResumeEvent;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.event.PaperUserEvent;

public final class PaperConnectionResumeEvent extends PaperUserEvent implements RookConnectionResumeEvent {

    public PaperConnectionResumeEvent(RookUser user) {
        super(user);
    }
}
