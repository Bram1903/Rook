/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.attachment;

import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class Attachments {
    private final Object lock = new Object();
    private final LimitedLogger failures;
    private volatile List<Attachment<?>> all = List.of();

    public Attachments(LimitedLogger failures) {
        this.failures = failures;
    }

    LimitedLogger failures() {
        return failures;
    }

    public <T> Attachment<T> attach(
            UserEvent<?> event, Function<? super ProtocolUser, ? extends @Nullable T> factory, boolean concurrent) {
        synchronized (lock) {
            Attachment<T> attached = new Attachment<>(all.size(), factory, concurrent, event);
            List<Attachment<?>> next = new ArrayList<>(all);
            next.add(attached);
            all = List.copyOf(next);
            return attached;
        }
    }

    List<Attachment<?>> all() {
        return all;
    }
}
