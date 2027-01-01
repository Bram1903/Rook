/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.firework;

import ac.rook.protocol.world.item.component.value.firework.FireworkExplosion.Shape;

import java.util.List;

public final class FireworkShapes {
    private static final List<Shape> SHAPES =
            List.of(Shape.SMALL_BALL, Shape.LARGE_BALL, Shape.STAR, Shape.CREEPER, Shape.BURST);

    public List<Shape> shapes() {
        return SHAPES;
    }
}
