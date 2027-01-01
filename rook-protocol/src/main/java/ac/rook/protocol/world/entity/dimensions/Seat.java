/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.world.entity.EntityType;

public record Seat(EntityType passenger, int index, int count) {
    public static Seat of(EntityType passenger, int index, int count) {
        if (index < 0 || index >= count) {
            throw new IllegalArgumentException("A seat's index is from 0 to below " + count + ", not " + index);
        }
        return new Seat(passenger, index, count);
    }
}
