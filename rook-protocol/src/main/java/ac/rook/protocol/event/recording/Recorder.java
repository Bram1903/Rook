/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.recording;

import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.user.UserEvent;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface Recorder {

    void packet(RecordedPacket packet);

    default void unreadable(UnreadablePacket packet) {}

    default void event(UserEvent<?> event, long nanos) {}

    default void closed(Origin origin, @Nullable String reason, long nanos) {}
}
