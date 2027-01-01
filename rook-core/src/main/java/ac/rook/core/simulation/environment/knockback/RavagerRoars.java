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
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.replica.movement.roar.StunnedRavager;
import ac.rook.core.player.replica.movement.roar.StunnedRavagers;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.velocity.knockback.RavagerRoar;
import ac.rook.core.state.TriState;

public final class RavagerRoars {

    private final StunnedRavagers stunned;
    private final ClientTicks ticks;
    private final RavagerRoar roar = new RavagerRoar();
    private final Area ravager = new Area();

    public RavagerRoars(StunnedRavagers stunned, ClientTicks ticks) {
        this.stunned = stunned;
        this.ticks = ticks;
    }

    public void applyTo(Tick tick, MutableBox pushed) {
        Area push = tick.roar().set(0.0, 0.0, 0.0);
        // only a mount may tick after a ravager that was there first
        long tickCount = ticks.count() + (tick.mover() == Mover.PLAYER ? 0 : 1);
        for (int index = 0; index < stunned.count(); index++) {
            StunnedRavager each = stunned.get(index);
            TriState roars = each.ravager().present().and(each.ravager().dying().not());
            if (roars.canBeTrue() && each.roarsFrom() <= tickCount) {
                push(each.ravager(), pushed, tick, push);
            }
        }
    }

    private void push(TrackedEntity roaring, MutableBox pushed, Tick tick, Area into) {
        PossiblePosition position = roaring.position().now();
        if (KnockbackSource.roarReaches(roaring, position, pushed)) {
            KnockbackSource.set(position, ravager);
            roar.push(ravager, tick.current(), into);
        }
    }
}
