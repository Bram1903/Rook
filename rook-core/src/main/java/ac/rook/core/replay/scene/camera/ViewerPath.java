/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.camera;

import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.vector.Vector3d;

import java.util.ArrayList;
import java.util.List;

public record ViewerPath(Vector3d position, Vector3d step, boolean moving) {

    private static final double WIDTH = 0.6;
    private static final double HEIGHT = 1.8;
    private static final double TOLERANCE = 0.001;
    private static final double MARGIN = 0.3;
    private static final int TICKS_AHEAD = 4; // until their client has the game mode

    public List<Box> bodies() {
        List<Box> bodies = new ArrayList<>();
        bodies.add(body(0).deflate(TOLERANCE));
        for (int ticks = 0; moving && ticks <= TICKS_AHEAD; ticks++) {
            bodies.add(body(ticks).inflate(MARGIN));
        }
        return bodies;
    }

    private Box body(int ticks) {
        double x = position.x() + step.x() * ticks;
        double y = position.y() + step.y() * ticks;
        double z = position.z() + step.z() * ticks;
        return Box.ofSize(Vector3d.of(x, y + HEIGHT / 2, z), WIDTH, HEIGHT, WIDTH);
    }
}
