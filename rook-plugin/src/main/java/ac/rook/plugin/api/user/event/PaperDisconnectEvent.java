/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.user.event;

import ac.rook.api.user.RookDisconnectReason;
import ac.rook.api.user.RookUser;
import ac.rook.api.user.event.RookDisconnectEvent;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

@Getter
public final class PaperDisconnectEvent extends PaperUserEvent implements RookDisconnectEvent {

    private final RookDisconnectReason reason;
    private final String details;

    public PaperDisconnectEvent(RookUser user, RookDisconnectReason reason, String details) {
        super(user);
        this.reason = reason;
        this.details = details;
    }
}
