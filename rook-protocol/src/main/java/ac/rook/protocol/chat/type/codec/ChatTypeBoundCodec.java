/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.type.codec;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.type.ChatType;
import ac.rook.protocol.chat.type.ChatTypeBound;
import ac.rook.protocol.chat.type.ChatTypeDefinition;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.holder.Holder;

import java.util.Objects;

public final class ChatTypeBoundCodec implements Codec<ChatTypeBound> {
    private final Codec<Holder<ChatType, ChatTypeDefinition>> chatType;
    private final Codec<Text> name;
    private final NullableCodec<Text> targetName;

    public ChatTypeBoundCodec(Codec<Holder<ChatType, ChatTypeDefinition>> chatType, Codec<Text> text) {
        this.chatType = chatType;
        this.name = text;
        this.targetName = new OptionalValueCodec<>(text);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = chatType.skip(buffer, index, end);
        at = at < 0 ? -1 : name.skip(buffer, at, end);
        return at < 0 ? -1 : targetName.skip(buffer, at, end);
    }

    @Override
    public ChatTypeBound decode(Buffer buffer, int index) {
        int nameAt = chatType.skip(buffer, index, buffer.length());
        int targetAt = name.skip(buffer, nameAt, buffer.length());
        Holder<ChatType, ChatTypeDefinition> sent = chatType.decode(buffer, index);
        Text sentName = name.decode(buffer, nameAt);
        ChatType entry = sent.entry();
        ChatTypeBound bound = entry != null
                ? ChatTypeBound.of(entry, sentName)
                : ChatTypeBound.of(Objects.requireNonNull(sent.definition()), sentName);
        return bound.withTargetName(targetName.decode(buffer, targetAt));
    }

    @Override
    public int encode(Buffer buffer, int index, ChatTypeBound value) {
        ChatType entry = value.chatType();
        Holder<ChatType, ChatTypeDefinition> holder = entry != null
                ? Holder.reference(entry)
                : Holder.direct(Objects.requireNonNull(value.chatTypeDefinition()));
        int at = chatType.encode(buffer, index, holder);
        at = name.encode(buffer, at, value.name());
        return targetName.encode(buffer, at, value.targetName());
    }
}
