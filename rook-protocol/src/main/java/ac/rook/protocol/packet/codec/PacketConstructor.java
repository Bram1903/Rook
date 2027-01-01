/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.type.PacketType;

import java.util.function.Function;

public final class PacketConstructor {
    private final PacketType<?> type;
    private final PacketLayout codec;
    private final Function<FieldValues, ? extends Packet> constructor;

    PacketConstructor(PacketType<?> type, PacketLayout codec, Function<FieldValues, ? extends Packet> constructor) {
        this.type = type;
        this.codec = codec;
        this.constructor = constructor;
    }

    public PacketType<?> type() {
        return type;
    }

    public PacketLayout codec() {
        return codec;
    }

    public FieldValues values() {
        return new FieldValues(type, codec);
    }

    public Packet passing() {
        return construct(FieldValues.passing(type, codec));
    }

    public Packet create() {
        return construct(FieldValues.created(type, codec));
    }

    public Packet construct(FieldValues values) {
        return constructor.apply(values);
    }

    public FieldValues decode(Buffer bytes, int start, int end) {
        FieldValues decoded = values();
        decoded.read(bytes, start, end);
        return decoded;
    }
}
