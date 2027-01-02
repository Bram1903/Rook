/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.start;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.push.block.PushOut;
import ac.rook.core.simulation.push.fluid.BubbleColumn;
import ac.rook.core.simulation.push.fluid.PlayerCurrent;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.Climb;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.travel.air.FlyingSpeed;
import ac.rook.core.simulation.travel.air.Gravity;
import ac.rook.core.simulation.travel.fluid.JumpOutOfFluid;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

final class DismountVelocities {

    private static final double FLIGHT_KEYS = 3.0; // LocalPlayer.aiStep, which a passenger who flies runs too

    private final BubbleColumn bubbleColumn = new BubbleColumn();
    private final Area motion = new Area();

    private final double pushedOut;

    public DismountVelocities(Protocol protocol) {
        boolean pushesPassenger = !protocol.isAtLeast(Release.V26_3); // LocalPlayer.aiStep
        this.pushedOut = pushesPassenger ? (PushOut.PUSH + FlyingSpeed.SPRINTING_AIR_SPEED) * AirTravel.AIR_DRAG : 0.0;
    }

    public void collect(Tick tick, PossibleVelocities into) {
        double flying = tick.flight().flyingSpeed().max() * FlyingSpeed.SPRINTING_FLIGHT;
        double sideways = Math.max(Math.max(FlyingSpeed.SPRINTING_AIR_SPEED, pushedOut), flying);
        Span gravity = tick.attributes().gravity();
        double lift = Math.max(Gravity.maxLevitation(tick), -gravity.min());
        motion.x().set(-sideways, sideways);
        double keys = tick.flight().allowed() ? tick.flight().flyingSpeed().max() * FLIGHT_KEYS : 0.0;
        double fall = (gravity.max() + keys) * AirTravel.airDrag(tick, true);
        motion.y().set(-fall, Math.max(lift, Math.max(flying, keys)));
        motion.z().set(-sideways, sideways);
        if (tick.vehicle().seat().inFluid()) {
            double flow = PlayerCurrent.WATER_FLOW_SCALE;
            motion.x().add(-flow, flow);
            motion.y().add(-flow, 0.0);
            motion.z().add(-flow, flow);
        }
        if (tick.vehicle().seat().inFluid() && tick.vehicle().seat().besideBlock()) {
            motion.y().include(JumpOutOfFluid.JUMP_OUT);
        }
        if (tick.vehicle().seat().climbable()) {
            motion.y().include(Climb.CLIMB_SPEED);
        }
        bubbleColumn.include(tick, tick.vehicle().seat().bubbleColumns(), motion);
        motion.include(tick.vehicle().seat().motion());
        EntityPush push = tick.vehicle().seat().push();
        motion.x().add(push.x().min(), push.x().max());
        motion.z().add(push.z().min(), push.z().max());
        boolean spins = tick.spin().spinning();
        into.add(motion, Knockbacks.NONE, spins);
        into.add(motion, tick.knockbacks().newestCertain(), spins);
        into.add(motion, tick.knockbacks().newestPossible(), spins);
    }
}
