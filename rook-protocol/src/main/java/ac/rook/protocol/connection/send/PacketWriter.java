/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.send;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.UnwritableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.codec.PacketConstructor;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.ProtocolCodecs;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.pipeline.Position;

public final class PacketWriter {
    private static final VarIntCodec VAR_INT = new VarIntCodec();

    private final Release release;
    private final ProtocolCodecs codecs;

    public PacketWriter(Release release, ProtocolCodecs codecs) {
        this.release = release;
        this.codecs = codecs;
    }

    public SentPacket write(Packet packet, Position position) {
        PacketType<?> type = packet.type();
        if (packet.values().passing()) {
            throw new IllegalStateException("Failed to send " + type + ": it is the one listened to, send a copy");
        }
        PacketConstructor target = codecs.table().constructor(type);
        if (target == null) {
            throw new IllegalArgumentException("Failed to send " + type + ": " + release.name() + " does not have it");
        }
        Buffer bytes = new Buffer();
        int fieldsStart = VAR_INT.encode(bytes, 0, codecs.packets().id(type));
        encodeFields(packet, target, bytes, fieldsStart);
        return new SentPacket(type, position, Origin.ROOK, bytes);
    }

    private void encodeFields(Packet packet, PacketConstructor target, Buffer buffer, int fieldsStart) {
        FieldValues values = packet.values();
        FieldValues written = values.layout() == target.codec() ? values : target(values, target);
        try {
            if (written != values) {
                values.writeInto(written);
                packet.writeInto(written);
            }
            written.encode(buffer, fieldsStart);
        } catch (UnwritableField thrown) {
            throw new IllegalArgumentException(
                    failed(packet) + release.name() + " cannot write its "
                            + (thrown.name() == null ? "field " + thrown.field() : thrown.name()),
                    thrown);
        } catch (RuntimeException thrown) {
            int missing = written.missing();
            throw new IllegalArgumentException(
                    failed(packet)
                            + (missing >= 0
                                    ? "its field " + missing + " was never set"
                                    : release.name() + " cannot write one of its fields"),
                    thrown);
        }
    }

    private static String failed(Packet packet) {
        return "Failed to send " + packet.type() + ": ";
    }

    private static FieldValues target(FieldValues values, PacketConstructor target) {
        return values.created() ? FieldValues.created(values.type(), target.codec()) : target.values();
    }
}
