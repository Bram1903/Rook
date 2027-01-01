/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.knockback;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.connection.update.ServerUpdate;
import ac.rook.core.player.replica.movement.fishing.CastHook;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.protocol.geometry.shape.Box;

final class KnockbackSource {

    private static final double HOOK_HEIGHT = 0.8; // FishingHook.tick, hookedIn.getY(0.8)

    private static final double ROAR_REACH = 4.0; // Ravager.roar

    private KnockbackSource() {}

    // FishingHook.pullEntity
    static void hookPull(
            Knockback into, PossiblePosition angler, CastHook hook, Tick tick, double minHeight, double maxHeight) {
        set(angler, into.source());
        into.hook().x().set(tick.previous().x(), tick.beforePrevious().x());
        into.hook()
                .y()
                .set(tick.previous().y(), tick.beforePrevious().y())
                .add(minHeight * HOOK_HEIGHT, maxHeight * HOOK_HEIGHT);
        into.hook().z().set(tick.previous().z(), tick.beforePrevious().z());
        hook.includePosition(into.hook(), tick.mover());
    }

    static void ravagerRoar(Knockback into, ServerUpdate roar, MutableBox pushed) {
        TrackedEntity ravager = roar.source();
        PossiblePosition position = roar.sourcePosition();
        if (ravager == null || position == null || !roarReaches(ravager, position, pushed)) {
            into.set(roar.number(), Knockback.Kind.ADD, roar.applied());
            return;
        }
        into.set(roar.number(), Knockback.Kind.RAVAGER_ROAR, roar.applied());
        set(position, into.source());
    }

    static boolean roarReaches(TrackedEntity ravager, PossiblePosition position, MutableBox pushed) {
        Box box = ravager.dimensions().boundingBox(position);
        return MutableBox.empty().set(box).inflate(ROAR_REACH).intersects(pushed);
    }

    static void set(PossiblePosition at, Area into) {
        into.x().set(at.minX(), at.maxX());
        into.y().set(at.minY(), at.maxY());
        into.z().set(at.minZ(), at.maxZ());
    }
}
