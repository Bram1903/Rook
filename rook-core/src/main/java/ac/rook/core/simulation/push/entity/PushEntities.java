/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.entity;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.math.Area;
import ac.rook.core.simulation.tick.Tick;

public final class PushEntities {

    public void widen(Tick tick, Area velocity) {
        EntityPush push = tick.entityPush();
        velocity.x().add(push.x().min(), push.x().max());
        velocity.z().add(push.z().min(), push.z().max());
    }
}
