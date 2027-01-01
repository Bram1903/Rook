/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.collision.sent.MovementThreshold;
import ac.rook.core.simulation.input.horizontal.ApplyInput;
import ac.rook.core.simulation.input.horizontal.AttackSlowdown;
import ac.rook.core.simulation.input.vertical.FlyingInput;
import ac.rook.core.simulation.input.vertical.GoDownInWater;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.input.vertical.RiptideLaunch;
import ac.rook.core.simulation.push.block.PushOut;
import ac.rook.core.simulation.push.fluid.PlayerCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.Travel;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.release.Protocol;

// LocalPlayer.aiStep, LivingEntity.aiStep
public final class AiStep {

    private final AttackSlowdown attackSlowdown = new AttackSlowdown();
    private final PlayerCurrent current;
    private final PushOut pushOut = new PushOut();
    private final GoDownInWater goDownInWater = new GoDownInWater();
    private final DeadZone deadZone;
    private final ApplyInput applyInput;
    private final RiptideLaunch riptideLaunch;
    private final Jump jump;
    private final FlyingInput flyingInput;
    private final Travel travel;
    private final MovementThreshold movementThreshold;

    public AiStep(Protocol protocol, Sine sine, Jump jump, Travel travel, MovementThreshold movementThreshold) {
        this.current = new PlayerCurrent();
        this.deadZone = DeadZone.ofPlayer(protocol);
        this.applyInput = new ApplyInput(protocol);
        this.riptideLaunch = new RiptideLaunch(sine);
        this.jump = jump;
        this.flyingInput = new FlyingInput(jump);
        this.travel = travel;
        this.movementThreshold = movementThreshold;
    }

    public void simulate(Tick tick, Branch branch) {
        riptideLaunch.apply(tick, branch);
        attackSlowdown.apply(tick, branch);
        current.widen(tick, branch);
        pushOut.widen(tick, branch);
        goDownInWater.apply(branch);
        flyingInput.apply(tick, branch);
        deadZone.apply(branch.movement());
        applyInput.apply(tick, branch);
        jump.apply(tick, branch);
        travel.beforeMove(tick, branch);
        movementThreshold.widen(branch.movement());
    }
}
