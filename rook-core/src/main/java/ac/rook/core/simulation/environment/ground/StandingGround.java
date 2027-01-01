/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.border.WorldBorder;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.core.world.collision.ground.StandingQuery;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import lombok.Getter;

public final class StandingGround implements SetbackGround {

    private static final double CENTER = 1.0E-3; // a wall the player is in does not hold it up

    private final StandingQuery query;
    private final EntityColliders entities;
    private final WorldBorder border;
    private final PlayerSize size;
    private final MutableBox box = MutableBox.empty();

    @Getter
    private final ServerSurroundings surroundings;

    public StandingGround(
            StandingQuery query,
            EntityColliders entities,
            ServerSurroundings surroundings,
            WorldBorder border,
            PlayerSize size) {
        this.query = query;
        this.entities = entities;
        this.surroundings = surroundings;
        this.border = border;
        this.size = size;
    }

    @Override
    public TriState fits(Location at, Pose pose) {
        return query.fits(box(at, pose));
    }

    @Override
    public MutableBox box(Location at, Pose pose) {
        if (pose == Pose.STANDING) {
            return size.standingBox(at, box);
        }
        return pose == Pose.CROUCHING ? size.crouchingBox(at, box) : size.swimmingBox(at, box);
    }

    @Override
    public TriState insideBorder(Location at) {
        return border.isWithinBounds(at.x(), at.z());
    }

    @Override
    public double restingBelow(Location at, double reach) {
        boolean inBlock = fits(at, Pose.SWIMMING).isFalse();
        MutableBox standing = size.standingBox(at, box);
        if (entities.carries(standing)) {
            return standing.minY();
        }
        if (inBlock) {
            double inset = (standing.maxX() - standing.minX()) / 2.0 - CENTER;
            standing.deflate(inset, 0.0, inset);
        }
        return query.restingBelow(standing, reach);
    }
}
