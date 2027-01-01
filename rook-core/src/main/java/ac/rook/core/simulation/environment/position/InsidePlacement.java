/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.position;

import ac.rook.core.player.replica.status.attributes.AppliedScale;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.change.prediction.Predictions;

// BlockItem.canPlace puts no block where the player is, and they collide with it from then on. Only what sets their
// position or lets them grow can bring them into one, until the server wrote it
public final class InsidePlacement {

    private final Predictions predictions;
    private final AppliedScale scale;

    public InsidePlacement(Predictions predictions, AppliedScale scale) {
        this.predictions = predictions;
        this.scale = scale;
    }

    public void applyTo(Tick tick) {
        boolean positionSet = tick.teleports().teleported()
                || tick.spawn().newPlayer()
                || tick.mover().vehicle()
                || tick.vehicle().passenger().canBeTrue()
                || tick.spectator().canBeTrue()
                || tick.pose().sleeping().canBeTrue();
        boolean mayGrow = scale.possibleCount() > 1; // LivingEntity.tick, refreshDimensions
        tick.insidePlacement(predictions.any() && (tick.insidePlacement() || positionSet || mayGrow));
    }
}
