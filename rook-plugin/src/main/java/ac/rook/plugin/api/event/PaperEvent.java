/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.event;

import ac.rook.api.event.RookEvent;

public abstract class PaperEvent implements RookEvent {

    private boolean cancelled;
    private boolean frozen;

    public final boolean cancelled() {
        return cancelled;
    }

    public final void cancelled(boolean cancelled) {
        requireNotFinal();
        this.cancelled = cancelled;
    }

    // whether a listener may take long
    public boolean mayBlock() {
        return false;
    }

    // before a listener changes anything of the event
    protected final void requireNotFinal() {
        if (frozen) {
            throw new IllegalStateException("The event can no longer be changed");
        }
    }

    final void freeze() {
        frozen = true;
    }
}
