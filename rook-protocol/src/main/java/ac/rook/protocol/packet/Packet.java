/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet;

import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.packet.type.PacketType;

import java.util.function.IntUnaryOperator;

public abstract sealed class Packet permits ClientboundPacket, ServerboundPacket {
    protected final FieldValues values;

    Packet(FieldValues values) {
        this.values = values;
    }

    public PacketType<?> type() {
        return values.type();
    }

    public FieldValues values() {
        return values;
    }

    public abstract void codecs(CodecsByRelease codecs);

    public final void mapEntityIds(IntUnaryOperator ids) {
        mapIds(new EntityIdMapper(values, ids));
    }

    protected void mapIds(EntityIdMapper ids) {}

    public void writeInto(FieldValues written) {}
}
