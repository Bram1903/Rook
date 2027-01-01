/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.EntityIdMapper;

public abstract class EntityPacket extends ClientboundPacket {
    protected static final IntField ENTITY_ID = new IntField(0);
    private static final VarIntCodec VAR_INT = new VarIntCodec();
    private static final int MAX_ID_BYTES = 5;

    private int found;
    private int afterId;

    protected EntityPacket(FieldValues values) {
        super(values);
    }

    public final int entityId() {
        if (!values.unchanged()) {
            return values.intAt(ENTITY_ID);
        }
        values.within(afterId(), 0);
        return (int) VAR_INT.decode(values.sentBuffer(), values.start());
    }

    public final int afterId() {
        if (found != values.reads()) {
            afterId = findAfterId();
            found = values.reads();
        }
        return afterId;
    }

    // every byte of a varint but its last is below zero
    private int findAfterId() {
        Buffer buffer = values.sentBuffer();
        int index = values.start();
        while (buffer.byteAt(index) < 0) {
            index++;
        }
        if (index - values.start() >= MAX_ID_BYTES) {
            throw new IllegalStateException("The entity id of " + type() + " is too long");
        }
        return index + 1;
    }

    public final void entityId(int entityId) {
        values.set(ENTITY_ID, entityId);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }
}
