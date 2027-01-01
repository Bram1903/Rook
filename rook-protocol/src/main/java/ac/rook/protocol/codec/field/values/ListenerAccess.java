/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.values;

import org.jspecify.annotations.Nullable;

// a connection points its packet at the next one, so it is read on its thread and only inside a listener
final class ListenerAccess {

    private @Nullable Thread thread;
    private boolean changeable;

    void open(boolean changeable) {
        this.thread = Thread.currentThread();
        this.changeable = changeable;
    }

    void close() {
        thread = null;
    }

    boolean readable() {
        return thread == Thread.currentThread();
    }

    boolean changeable() {
        return changeable && readable();
    }
}
