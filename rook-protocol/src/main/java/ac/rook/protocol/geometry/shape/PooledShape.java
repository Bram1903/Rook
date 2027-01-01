/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.shape;

import java.util.List;

public final class PooledShape {
    private final Shape shape;

    public PooledShape(List<Box> boxes) {
        Shape read = Shape.of(boxes);
        this.shape = read.equals(Shape.FULL_BLOCK) ? Shape.FULL_BLOCK : read;
    }

    public Shape shape() {
        return shape;
    }
}
