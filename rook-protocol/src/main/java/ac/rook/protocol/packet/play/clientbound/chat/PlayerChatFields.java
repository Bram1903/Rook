/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.chat;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.message.FilterMask;
import ac.rook.protocol.chat.signature.MessageSignature;
import ac.rook.protocol.chat.type.ChatTypeBound;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PlayerChatFields {
    public static final IntField GLOBAL_INDEX = new IntField(0);
    public static final ObjectField<UUID> SENDER = new ObjectField<>(1);
    public static final IntField INDEX = new IntField(2);
    public static final NullableField<MessageSignature> SIGNATURE = new NullableField<>(3);
    public static final NullableField<String> CONTENT = new NullableField<>(4);
    public static final ObjectField<Instant> TIME_STAMP = new ObjectField<>(5);
    public static final LongField SALT = new LongField(6);
    public static final NullableField<List<MessageSignature.Packed>> LAST_SEEN = new NullableField<>(7);
    public static final NullableField<Text> UNSIGNED_CONTENT = new NullableField<>(8);
    public static final ObjectField<FilterMask> FILTER_MASK = new ObjectField<>(9);
    public static final ObjectField<ChatTypeBound> CHAT_TYPE = new ObjectField<>(10);
}
