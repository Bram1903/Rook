/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.ray.Ray;

import java.util.ArrayList;
import java.util.List;

final class NearEntities {

    static final double PICK_RADIUS = 1.0; // Projectile.getPickRadius

    private final Entities entities;
    private final List<TrackedEntity> near = new ArrayList<>();
    private final MutableBox around = MutableBox.empty();
    private final PossiblePosition largest = new PossiblePosition();
    private boolean current;

    NearEntities(Entities entities) {
        this.entities = entities;
    }

    void clear() {
        current = false;
    }

    boolean current() {
        return current;
    }

    List<TrackedEntity> list() {
        return near;
    }

    boolean mayHit(Ray ray, int eye, double distance) {
        for (int index = 0; index < near.size(); index++) {
            TrackedEntity entity = near.get(index);
            boolean standsAlone =
                    entity.riding().vehicleCertain() && entity.riding().mayStandAlone();
            if (!standsAlone || ray.nearest(eye, entity.largestBox(largest), PICK_RADIUS) < distance) {
                return true;
            }
        }
        return false;
    }

    // ProjectileUtil.getEntityHitResult passes over the root vehicle
    void update(PossiblePosition bounds, Vehicle vehicle) {
        current = true;
        near.clear();
        around.set(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ());
        entities.near(around, near);
        if (vehicle.riding().canBeTrue()) {
            passOver(vehicle);
        }
    }

    private void passOver(Vehicle vehicle) {
        TrackedEntity on = vehicle.newest();
        boolean isRoot =
                on != null && on.riding().vehicleCertain() && on.riding().mayStandAlone();
        if (isRoot) {
            near.removeIf(entity -> vehicle.mayRide(entity.id()));
        } else {
            near.clear();
        }
    }
}
