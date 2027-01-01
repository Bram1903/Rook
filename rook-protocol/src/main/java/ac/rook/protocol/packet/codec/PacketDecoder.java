/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.ProtocolCodecs;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

public final class PacketDecoder {
    private static final VarIntCodec IDS = new VarIntCodec();

    private final ProtocolCodecs codecs;

    public PacketDecoder(ProtocolCodecs codecs) {
        this.codecs = codecs;
    }

    @SuppressWarnings("unchecked")
    public <P extends Packet> P decode(PacketType<P> type, byte[] packet, @Nullable ProtocolUser user) {
        PacketConstructor constructor = codecs.table().constructor(type);
        if (constructor == null) {
            throw failed(type, "protocol " + codecs.ids().protocol().number() + " does not have it");
        }
        Buffer bytes = Buffer.wrap(packet.clone());
        int fields = IDS.skip(bytes, 0, packet.length);
        int expected = codecs.packets().id(type);
        if (fields < 0 || (int) IDS.decode(bytes, 0) != expected) {
            throw failed(type, "the bytes do not start with its id " + expected);
        }
        FieldValues values = constructor.decode(bytes, fields, packet.length);
        if (!values.check()) {
            throw failed(
                    type,
                    "its field codec " + values.failedField() + " of "
                            + values.layout().size() + " fails at byte " + values.failedOffset() + " of "
                            + packet.length);
        }
        Packet decoded = constructor.construct(values);
        if (user != null && decoded instanceof SetEntityData entityData) {
            entityData.entityTypeOf(user);
        }
        return (P) decoded;
    }

    private static IllegalArgumentException failed(PacketType<?> type, String why) {
        return new IllegalArgumentException("Failed to decode " + type + ": " + why);
    }
}
