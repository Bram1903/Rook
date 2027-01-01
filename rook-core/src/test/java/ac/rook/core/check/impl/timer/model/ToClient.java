/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.timer.model;

import ac.rook.protocol.world.dimension.Dimension;

// what the server sends that the model's client reads, in the order it was sent
sealed interface ToClient {

    record Ping(int id) implements ToClient {}

    record TickingState(float tickRate, boolean frozen) implements ToClient {}

    record TickingStep(int steps) implements ToClient {}

    // the login packet, or a respawn into dimension
    record Level(Dimension dimension, boolean login) implements ToClient {}
}
