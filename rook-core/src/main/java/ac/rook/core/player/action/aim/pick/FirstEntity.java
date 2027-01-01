/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.ray.Ray;
import org.jspecify.annotations.Nullable;

import java.util.List;

// ProjectileUtil.getEntityHitResult: the first entity every point of an eye meets, wherever the entity may be
final class FirstEntity {

    private final PossiblePosition box = new PossiblePosition();
    private boolean walked;
    private double distance;
    private @Nullable TrackedEntity entity;

    void clear() {
        walked = false;
    }

    void walk(List<TrackedEntity> near, Ray ray, int eye, long tick, double minRange, IgnoredEntities ignored) {
        if (walked) {
            return;
        }
        walked = true;
        entity = null;
        distance = Ray.NO_HIT;
        for (int index = 0; index < near.size(); index++) {
            TrackedEntity next = near.get(index);
            if (ignored.ignores(next)) {
                continue;
            }
            boolean standsAlone =
                    next.riding().vehicleCertain() && next.riding().mayStandAlone();
            if (standsAlone && ray.nearest(eye, next.largestBox(box), 0.0) >= distance) {
                continue;
            }
            // an entity around the eye lets the pick take any other
            if (ray.nearest(eye, next.boundingBox(tick, box), 0.0) == 0.0) {
                entity = null;
                return;
            }
            if (standsAlone
                    && next.present().isTrue()
                    && next.spectator().isFalse()
                    && next.certainBox(tick, box) != null) {
                stopAt(next, ray.certainDistance(eye, box), minRange);
            }
        }
    }

    @Nullable
    TrackedEntity before(double target) {
        return distance < target ? entity : null;
    }

    private void stopAt(TrackedEntity next, double nextDistance, double minRange) {
        if (nextDistance >= minRange && nextDistance < distance) {
            distance = nextDistance;
            entity = next;
        }
    }
}
