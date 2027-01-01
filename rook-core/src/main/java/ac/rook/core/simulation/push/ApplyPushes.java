/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.MoveResult;
import ac.rook.core.simulation.push.block.BlockPush;
import ac.rook.core.simulation.push.block.HoneySlide;
import ac.rook.core.simulation.push.block.SlimeStep;
import ac.rook.core.simulation.push.entity.PushEntities;
import ac.rook.core.simulation.push.entity.RocketBoost;
import ac.rook.core.simulation.push.entity.SpinBounce;
import ac.rook.core.simulation.push.fluid.BubbleColumn;
import ac.rook.core.simulation.push.fluid.Geyser;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.protocol.geometry.rotation.Sine;

public final class ApplyPushes {

    public static final int BOAT_BLOCK_EFFECTS = 2; // AbstractBoat.tick calls applyEffectsFromBlocks twice

    private final SlimeStep slimeStep = new SlimeStep();
    private final HoneySlide honeySlide = new HoneySlide();
    private final BubbleColumn bubbleColumn = new BubbleColumn();
    private final SpinBounce spinBounce = new SpinBounce();
    private final RocketBoost rocketBoost;
    private final PushEntities pushEntities = new PushEntities();
    private final Geyser geyser = new Geyser();
    private final BlockPush blockPush = new BlockPush();

    public ApplyPushes(Sine sine) {
        this.rocketBoost = new RocketBoost(sine);
    }

    public void widen(Tick tick, MoveResult move, boolean spinBounces, boolean pushed, Area velocity) {
        int times = tick.mover() == Mover.BOAT ? BOAT_BLOCK_EFFECTS : 1;
        for (int time = 0; time < times; time++) {
            widenOnce(tick, move, spinBounces, pushed, velocity);
        }
        velocity.add(tick.roar());
    }

    private void widenOnce(Tick tick, MoveResult move, boolean spinBounces, boolean pushed, Area velocity) {
        slimeStep.widen(tick, move.shifting(), velocity);
        honeySlide.widen(tick, velocity);
        bubbleColumn.widen(tick, move.flying(), velocity);
        honeySlide.widen(tick, velocity);
        if (spinBounces) {
            spinBounce.apply(velocity);
        }
        rocketBoost.widen(tick, move.fallFlying(), velocity);
        if (pushed) {
            pushEntities.widen(tick, velocity);
        }
        geyser.widen(tick, move.flying(), velocity);
        blockPush.widen(tick, velocity);
    }
}
