/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry.internal;

import ac.rook.api.recording.entry.RookChatEntry;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

@ApiStatus.Internal
public final class ChatEntryBuilder extends EntryBuilder<RookChatEntry.Builder> implements RookChatEntry.Builder {

    private final String sender;
    private final String message;

    public ChatEntryBuilder(String sender, String message) {
        this.sender = named(sender);
        this.message = cut(message);
    }

    @Override
    RookChatEntry.Builder self() {
        return this;
    }

    @Override
    public RookChatEntry build() {
        return new Entry(sender, message, source(), data());
    }

    private record Entry(String sender, String message, String source, Map<String, String> data)
            implements RookChatEntry {}
}
