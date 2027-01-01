/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.registration;

import ac.rook.api.RookRegistration;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

final class Registration implements RookRegistration {

    private final AtomicBoolean active = new AtomicBoolean(true);
    private final Runnable end;
    private final Consumer<Registration> closed;

    Registration(Runnable end, Consumer<Registration> closed) {
        this.end = end;
        this.closed = closed;
    }

    @Override
    public boolean active() {
        return active.get();
    }

    @Override
    public void close() {
        if (active.compareAndSet(true, false)) {
            end.run();
            closed.accept(this);
        }
    }
}
