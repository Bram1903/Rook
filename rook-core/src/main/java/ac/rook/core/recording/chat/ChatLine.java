/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.chat;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

// one message of the chat, as plain text. The sender is empty where the server wrote the whole line
public record ChatLine(Kind kind, String sender, String message) {

    public static final String MESSAGE = "message";
    public static final EventType<ChatLine> TYPE = EventType.of(
            "chat",
            Field.text("kind", line -> line.kind().name()),
            Field.text("sender", ChatLine::sender),
            Field.text(MESSAGE, ChatLine::message));

    public enum Kind {
        TYPED,
        SHOWN
    }
}
