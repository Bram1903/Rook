/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.entity;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.RemoveEntities;

public final class RemoveEntitiesChange implements StateChange {
    private static final VarIntCodec VAR_INT = new VarIntCodec();

    @Override
    public void apply(Packet packet, ConnectionState state) {
        FieldValues values = packet.values();
        if (!(packet instanceof RemoveEntities removed) || !values.check()) {
            return;
        }
        if (!values.sent(RemoveEntities.ENTITY_IDS)) {
            IntList entityIds = removed.entityIds();
            for (int index = 0; index < entityIds.size(); index++) {
                state.entityRemoved(entityIds.get(index));
            }
            return;
        }
        Buffer buffer = values.sentBuffer();
        int end = values.sentEnd(RemoveEntities.ENTITY_IDS);
        int at = values.sentStart(RemoveEntities.ENTITY_IDS);
        int count = (int) VAR_INT.decode(buffer, at);
        at = VAR_INT.skip(buffer, at, end);
        for (int read = 0; read < count; read++) {
            state.entityRemoved((int) VAR_INT.decode(buffer, at));
            at = VAR_INT.skip(buffer, at, end);
        }
    }
}
