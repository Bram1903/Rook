/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch.condition;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;

final class MovingSlowly {

    private TriState crouching = TriState.FALSE;
    private TriState swimmingPose = TriState.FALSE;
    private TriState glidingPose = TriState.FALSE;
    private TriState outOfWater = TriState.TRUE;

    void update(Tick tick) {
        BlockCollision collision = tick.collision();
        outOfWater = collision.water().touches().not();
        TriState forced =
                collision.poses().standing().not().and(tick.pose().sleeping().not());
        crouching = tick.flight()
                .wasFlying()
                .not()
                .and(collision.poses().crouching())
                .and(tick.previousKeys().shift().or(forced));
        swimmingPose = tick.pose().swimming().or(swam(tick)).or(crawling(tick));
        TriState samePose = tick.pose().updated() || tick.pose().unchanged() ? TriState.UNKNOWN : TriState.TRUE;
        glidingPose = tick.flight().wasFallFlying().and(samePose).or(tick.pose().fallFlying());
    }

    TriState possible() {
        return crouching.or(swimmingPose).or(glidingPose);
    }

    TriState of(int conditions) {
        TriState upright = Condition.SWIMMING.in(conditions) ? TriState.FALSE : crouching;
        if (Condition.IN_WATER.in(conditions)) {
            return upright;
        }
        TriState crawling = Condition.FALL_FLYING.in(conditions) ? swimmingPose : swimmingPose.or(glidingPose);
        // Player.isVisuallyCrawling, a flight in water does not travel in it
        return upright.or(Condition.FLYING.in(conditions) ? crawling.and(outOfWater) : crawling);
    }

    // Player.updatePlayerPose, which keeps the pose of a swim until the end of the tick the swim ended in
    private static TriState swam(Tick tick) {
        return TriState.of(tick.fluid().mayHaveSwum()).and(TriState.UNKNOWN);
    }

    // Player.updatePlayerPose, where a spin and a glide fit as low as a crawl
    private static TriState crawling(Tick tick) {
        TriState crawling = tick.pose()
                .crawling()
                .and(tick.spin().wasAutoSpinAttack().not())
                .and(tick.flight().wasFallFlying().not());
        boolean newPose = tick.pose().updated() || tick.teleports().teleported();
        return newPose ? crawling.and(TriState.UNKNOWN) : crawling;
    }
}
