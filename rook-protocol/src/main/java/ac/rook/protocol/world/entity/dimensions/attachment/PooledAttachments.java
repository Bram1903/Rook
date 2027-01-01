/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment;

import ac.rook.protocol.geometry.vector.Vector3d;

import java.util.ArrayList;
import java.util.List;

public record PooledAttachments(Vector3d vehicle, List<Vector3d> passengers) {
    private static final Vector3d FEET = Vector3d.of(0.0, 0.0, 0.0);

    public PooledAttachments {
        if (passengers.isEmpty()) {
            throw new IllegalArgumentException("Attachments hold at least one passenger point");
        }
        passengers = List.copyOf(passengers);
    }

    public static PooledAttachments fallback(float height) {
        return new PooledAttachments(FEET, List.of(Vector3d.of(0.0, height, 0.0)));
    }

    public Vector3d passenger(int index) {
        return passengers.get(Math.clamp(index, 0, passengers.size() - 1));
    }

    public PooledAttachments scaled(float x, float y, float z) {
        List<Vector3d> scaled = new ArrayList<>(passengers.size());
        for (Vector3d passenger : passengers) {
            scaled.add(multiplied(passenger, x, y, z));
        }
        return new PooledAttachments(multiplied(vehicle, x, y, z), scaled);
    }

    private static Vector3d multiplied(Vector3d point, float x, float y, float z) {
        return Vector3d.of(point.x() * x, point.y() * y, point.z() * z);
    }
}
