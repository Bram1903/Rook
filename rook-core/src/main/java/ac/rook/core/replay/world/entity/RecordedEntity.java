/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity;

import ac.rook.core.replay.world.entity.move.EntityMovement;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.protocol.world.entity.EntityType;

public record RecordedEntity(int id, EntityType type, EntityMovement movement, LastPackets packets) {

    private static final int OBJECT_BYTES = 256;

    public EntityPosition position() {
        return movement.position();
    }

    long memory() {
        return OBJECT_BYTES + packets.memory();
    }

    RecordedEntity copy() {
        return new RecordedEntity(id, type, movement.copy(), packets.copy());
    }
}
