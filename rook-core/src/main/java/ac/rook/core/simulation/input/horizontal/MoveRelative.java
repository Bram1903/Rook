/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.horizontal;

import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.protocol.geometry.rotation.Sine;

public final class MoveRelative {

    private static final double MIN_INPUT = 1.0E-7; // Entity.getInputVector

    private final Sine sine;
    private final Area added = new Area();

    public MoveRelative(Sine sine) {
        this.sine = sine;
    }

    public void add(Branch branch, float yaw, float minSpeed, float maxSpeed) {
        add(branch, 1.0, 1.0, yaw, minSpeed, maxSpeed);
    }

    public void add(Branch branch, double minScale, double maxScale, float yaw, float minSpeed, float maxSpeed) {
        added.clear();
        include(branch.minXxa(), branch.yya(), branch.minZza(), minScale, minSpeed, yaw);
        include(branch.maxXxa(), branch.yya(), branch.maxZza(), maxScale, maxSpeed, yaw);
        // one that fades sideways alone turns, and gets further on its arc than at either end
        if (branch.minXxa() * branch.maxZza() != branch.maxXxa() * branch.minZza()) {
            float xxa = (branch.minXxa() + branch.maxXxa()) / 2.0F;
            float zza = (branch.minZza() + branch.maxZza()) / 2.0F;
            include(xxa, branch.yya(), zza, maxScale, maxSpeed, yaw);
        }
        Area movement = branch.movement();
        movement.x().add(added.x().min(), added.x().max());
        movement.y().add(added.y().min(), added.y().max());
        movement.z().add(added.z().min(), added.z().max());
    }

    private void include(float xxa, float yya, float zza, double scale, float speed, float yaw) {
        double x = xxa * scale;
        double y = yya * scale;
        double z = zza * scale;
        double length = x * x + y * y + z * z;
        if (length < MIN_INPUT) {
            include(0.0, 0.0, 0.0);
            return;
        }
        if (length > 1.0) {
            double norm = Math.sqrt(length);
            x /= norm;
            y /= norm;
            z /= norm;
        }
        x *= speed;
        y *= speed;
        z *= speed;
        float sin = sine.sin(Degrees.toRadians(yaw));
        float cos = sine.cos(Degrees.toRadians(yaw));
        include(x * cos - z * sin, y, z * cos + x * sin);
    }

    private void include(double x, double y, double z) {
        added.x().include(x);
        added.y().include(y);
        added.z().include(z);
    }
}
