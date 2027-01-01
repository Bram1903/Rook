/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.type;

import ac.rook.protocol.chat.Text;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record ChatTypeBound(
        @Nullable ChatType chatType,
        @Nullable ChatTypeDefinition chatTypeDefinition,
        Text name,
        @Nullable Text targetName) {
    public static ChatTypeBound of(ChatType chatType, Text name) {
        return new ChatTypeBound(Objects.requireNonNull(chatType), null, name, null);
    }

    public static ChatTypeBound of(ChatTypeDefinition chatTypeDefinition, Text name) {
        return new ChatTypeBound(null, Objects.requireNonNull(chatTypeDefinition), name, null);
    }

    public ChatTypeBound withTargetName(@Nullable Text targetName) {
        return new ChatTypeBound(chatType, chatTypeDefinition, name, targetName);
    }
}
