/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.event.RookUserEvent;

public abstract class PaperUserEvent extends PaperEvent implements RookUserEvent {

    private final RookUser user;

    protected PaperUserEvent(RookUser user) {
        this.user = user;
    }

    @Override
    public final RookUser user() {
        return user;
    }
}
