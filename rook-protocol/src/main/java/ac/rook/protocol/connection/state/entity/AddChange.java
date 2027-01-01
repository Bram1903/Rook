/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.entity;

import ac.rook.protocol.connection.state.ConnectionState;
import ac.rook.protocol.connection.state.StateChange;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;
import java.util.function.ToIntFunction;

public final class AddChange<P extends Packet> implements StateChange {
    private final Class<P> packetClass;
    private final ToIntFunction<P> entityId;
    private final Function<P, @Nullable EntityType> entityType;

    public AddChange(Class<P> packetClass, ToIntFunction<P> entityId, Function<P, @Nullable EntityType> entityType) {
        this.packetClass = packetClass;
        this.entityId = entityId;
        this.entityType = entityType;
    }

    @Override
    public void apply(Packet packet, ConnectionState state) {
        if (packetClass.isInstance(packet)) {
            P added = packetClass.cast(packet);
            state.entityAdded(entityId.applyAsInt(added), entityType.apply(added));
        }
    }
}
