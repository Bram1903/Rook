/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.knockback;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;

// FishingHook.pullEntity
public final class HookPull {

    private static final double PULL = 0.1;

    private HookPull() {}

    public static void apply(Knockback knockback, Area velocity) {
        Area angler = knockback.source();
        Area hook = knockback.hook();
        pull(angler.x(), hook.x(), velocity.x());
        pull(angler.y(), hook.y(), velocity.y());
        pull(angler.z(), hook.z(), velocity.z());
    }

    private static void pull(Span angler, Span hook, Span velocity) {
        velocity.add((angler.min() - hook.max()) * PULL, (angler.max() - hook.min()) * PULL);
    }
}
