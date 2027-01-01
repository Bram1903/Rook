/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.attachment;

import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class Attachment<T> {
    private final int index;
    private final Function<? super ProtocolUser, ? extends @Nullable T> factory;
    private final boolean concurrent;
    private final UserEvent<?> event;

    Attachment(
            int index,
            Function<? super ProtocolUser, ? extends @Nullable T> factory,
            boolean concurrent,
            UserEvent<?> event) {
        this.index = index;
        this.factory = factory;
        this.concurrent = concurrent;
        this.event = event;
    }

    int index() {
        return index;
    }

    int eventBit() {
        return 1 << event.index();
    }

    UserEvent<?> event() {
        return event;
    }

    // read on any thread, and not on the user's alone
    boolean concurrent() {
        return concurrent;
    }

    @Nullable
    T create(ProtocolUser user) {
        return factory.apply(user);
    }

    @SuppressWarnings("unchecked")
    T cast(Object object) {
        return (T) object;
    }
}
