/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.collision.BlockCollisionQuery;

// a player goes on falling while its camera is on another entity, and keeps the ground it lands on through a teleport
public final class UnseenGround {

    private static final double MAX_FALL = 40.0; // looked at, further down there may be any

    private final BlockCollisionQuery collisionQuery;
    private final PlayerSize size;
    private final MutableBox box = MutableBox.empty();
    private double speed;
    private double fallen;

    public UnseenGround(BlockCollisionQuery collisionQuery, PlayerSize size) {
        this.collisionQuery = collisionQuery;
        this.size = size;
    }

    public void applyTo(Tick tick, boolean mayStand) {
        if (tick.movedUnseen()) {
            speed += tick.attributes().gravity().max();
            fallen += speed;
            tick.previous().onGround(mayStand || mayLand(tick));
        }
        if (tick.otherCamera().isFalse()) {
            speed = Math.max(0.0, -tick.movedY());
            fallen = 0.0;
        }
    }

    private boolean mayLand(Tick tick) {
        return fallen > MAX_FALL
                || collisionQuery
                        .groundWithin(size.standingBox(tick.previous(), box), fallen)
                        .canBeTrue();
    }
}
