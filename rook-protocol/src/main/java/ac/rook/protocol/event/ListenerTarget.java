/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event;

import ac.rook.protocol.event.packet.Stage;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.user.pipeline.Position;

public sealed interface ListenerTarget {

    record PacketStage(Position position, Stage stage, PacketType<?> type) implements ListenerTarget {}

    record Event(UserEvent<?> event) implements ListenerTarget {}

    record Recorders(Position position) implements ListenerTarget {}
}
