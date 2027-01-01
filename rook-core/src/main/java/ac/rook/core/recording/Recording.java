/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording;

import ac.rook.core.recording.event.EventType;

import java.util.Optional;

public interface Recording {

    void serverTickStart(long nanos);

    void serverTickEnd(long nanos);

    default boolean cancelled(Optional<String> plugin, String action, String subject, String details, long nanos) {
        Optional<String> by = plugin.isPresent() ? plugin : cancelledBefore(action, subject, details, nanos);
        if (by.isEmpty()) {
            return false;
        }
        event(CancelledAction.TYPE, new CancelledAction(action, subject, details, by.get()), nanos);
        return true;
    }

    default Optional<String> cancelledBefore(String action, String subject, String details, long nanos) {
        return Optional.empty();
    }

    <E> void event(EventType<E> type, E event, long nanos);

    void note(String key, String value, long nanos);

    default boolean mitigates() {
        return true;
    }

    default boolean punishes() {
        return true;
    }

    static Recording none() {
        return new None();
    }

    record None() implements Recording {

        @Override
        public void serverTickStart(long nanos) {}

        @Override
        public void serverTickEnd(long nanos) {}

        @Override
        public <E> void event(EventType<E> type, E event, long nanos) {}

        @Override
        public void note(String key, String value, long nanos) {}
    }
}
