/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation;

import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.protocol.geometry.direction.Rotation;

import java.util.Random;
import java.util.Set;

final class AlongTrack {

    private static final Rotation[] ROTATIONS = {new Rotation(0.0F, 0.0F), new Rotation(90.0F, 10.0F)};

    private AlongTrack() {}

    static EntityUpdate update(Random random, int ping, int tick, double x, double z) {
        if (random.nextInt(10) == 0) {
            return new EntityUpdate.Rotate(ROTATIONS[random.nextInt(ROTATIONS.length)], ping, tick);
        }
        if (random.nextInt(20) == 0) {
            return new EntityUpdate.Teleport(x + random.nextInt(16) / 8.0, 64.0, z, Set.of(), ROTATIONS[0], ping, tick);
        }
        int size = random.nextInt(4);
        double[] positions = new double[size * 3];
        float[] weights = new float[size];
        float[] yaws = new float[size];
        for (int step = 0; step < size; step++) {
            double length = random.nextInt(8) == 0 ? 0.0 : random.nextInt(5) / 10.0;
            x += length;
            positions[step * 3] = x;
            positions[step * 3 + 1] = 64.0;
            positions[step * 3 + 2] = z;
            weights[step] = length == 0.0 ? 1.0F : random.nextInt(6) == 0 ? 0.0F : (float) Math.min(length, 0.4);
            yaws[step] = random.nextInt(4) * 90.0F;
        }
        return new EntityUpdate.MinecartSteps(positions, weights, yaws, ping, tick);
    }
}
