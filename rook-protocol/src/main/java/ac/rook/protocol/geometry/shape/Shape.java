/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.shape;

import java.util.List;

public record Shape(List<Box> boxes) {

    public static final Shape FULL_BLOCK = of(List.of(new Box(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)));

    public static Shape of(List<Box> boxes) {
        return new Shape(List.copyOf(boxes));
    }

    public boolean isEmpty() {
        return boxes.isEmpty();
    }

    @Override
    public String toString() {
        return "Shape" + boxes;
    }
}
