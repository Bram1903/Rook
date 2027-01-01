/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.gameevent;

public record EntityPositionSource(int entityId, float yOffset) implements PositionSource {
    public EntityPositionSource withEntityId(int entityId) {
        return new EntityPositionSource(entityId, yOffset);
    }
}
