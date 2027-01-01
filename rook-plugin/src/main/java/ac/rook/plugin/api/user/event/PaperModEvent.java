/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.user.event;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.event.RookModEvent;
import ac.rook.plugin.api.event.PaperUserEvent;
import lombok.Getter;

@Getter
public final class PaperModEvent extends PaperUserEvent implements RookModEvent {

    private final String mod;

    public PaperModEvent(RookUser user, String mod) {
        super(user);
        this.mod = mod;
    }
}
