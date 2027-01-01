/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

import ac.rook.protocol.geometry.shape.Shape;

// BlockBehaviour.updateShape of a block that stays, from any of these sides
public record ShapeUpdate(int stateId, int sides, Shape solid) {}
