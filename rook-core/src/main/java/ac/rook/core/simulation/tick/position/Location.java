/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.position;

import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class Location {

    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private boolean onGround = true;
    private boolean horizontalCollision;

    public Location set(Location other) {
        x = other.x;
        y = other.y;
        z = other.z;
        yaw = other.yaw;
        pitch = other.pitch;
        onGround = other.onGround;
        horizontalCollision = other.horizontalCollision;
        return this;
    }

    public Location position(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    public double distanceTo(Vector3d position) {
        double byX = position.x() - x;
        double byY = position.y() - y;
        double byZ = position.z() - z;
        return Math.sqrt(byX * byX + byY * byY + byZ * byZ);
    }
}
