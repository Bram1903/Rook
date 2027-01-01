/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.sent;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.change.moving.Displacement;
import lombok.Getter;

@Getter
public final class SentMovement {

    private final Span x = new Span();
    private final Span y = new Span();
    private final Span z = new Span();

    public void update(Tick tick, Branch branch) {
        set(tick, branch.pushed());
        subtract(y, branch.lift());
        subtract(branch.interpolated());
    }

    public void update(Tick tick) {
        set(tick, true);
    }

    private void set(Tick tick, boolean pushed) {
        x.set(tick.movedX());
        y.set(tick.movedY());
        z.set(tick.movedZ());
        if (tick.vehicle().dismounted()) {
            subtract(tick.vehicle().interpolation().movement());
        }
        subtract(tick.collision().putBack());
        if (pushed) {
            subtract(tick.collision().pushed());
        }
    }

    private void subtract(Area interpolated) {
        subtract(x, interpolated.x());
        subtract(y, interpolated.y());
        subtract(z, interpolated.z());
    }

    private void subtract(Displacement displacement) {
        subtract(x, displacement.x());
        subtract(y, displacement.y());
        subtract(z, displacement.z());
    }

    private static void subtract(Span axis, Span moved) {
        axis.add(-moved.max(), -moved.min());
    }
}
