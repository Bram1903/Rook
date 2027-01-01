/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.flight;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.shape.Box;

import java.util.ArrayList;
import java.util.List;

// ProjectileUtil.getHitResultOnMoveVector
public final class FlightPath {

    static final double HIT_MARGIN = 0.3; // ProjectileUtil.DEFAULT_ENTITY_HIT_RESULT_MARGIN
    private static final double MAX_OVERHANG = 0.5; // past its own cell, FenceBlock
    private static final double MAX_WIDTH = 1.0;

    private final RookPlayer player;
    private final PlayerInPath playerInPath;
    private final List<TrackedEntity> near = new ArrayList<>();

    public FlightPath(RookPlayer player) {
        this.player = player;
        this.playerInPath = new PlayerInPath(player);
    }

    boolean exists(int entityId) {
        return isPlayer(entityId) || player.entities().entity(entityId) != null;
    }

    private boolean isPlayer(int entityId) {
        return entityId == player.user().entityId();
    }

    boolean mayHaveLeftPlayer(Flight flight, PossiblePosition at) {
        return isPlayer(flight.ownerId()) && playerInPath.mayHaveLeft(at, flight.below());
    }

    boolean isFree(Flight flight, PossiblePosition from, double x, double y, double z) {
        Box path = new Box(
                Math.min(from.minX(), from.minX() + x),
                Math.min(from.minY(), from.minY() + y),
                Math.min(from.minZ(), from.minZ() + z),
                Math.max(from.maxX(), from.maxX() + x),
                Math.max(from.maxY(), from.maxY() + y),
                Math.max(from.maxZ(), from.maxZ() + z));
        return clearOfBlocks(path) && clearOfEntities(flight, path) && clearOfPlayer(flight, from, x, y, z, path);
    }

    private boolean clearOfBlocks(Box path) {
        boolean withinBorder =
                player.world().border().isWithinBounds(path.minX(), path.minZ()).isTrue()
                        && player.world()
                                .border()
                                .isWithinBounds(path.maxX(), path.maxZ())
                                .isTrue();
        return withinBorder
                && player.world()
                        .moving()
                        .pistonNear(path.minX(), path.minY(), path.minZ(), path.maxX(), path.maxY(), path.maxZ())
                        .isFalse()
                && player.world()
                        .query()
                        .box(path)
                        .expand(0.0, MAX_OVERHANG, 0.0)
                        .containsAnySolid()
                        .result()
                        .isFalse()
                && player.world()
                        .query()
                        .box(path)
                        .expand(MAX_WIDTH)
                        .containsAnyFluid()
                        .result()
                        .isFalse();
    }

    private boolean clearOfEntities(Flight flight, Box path) {
        near.clear();
        player.entities()
                .near(
                        new Box(
                                path.minX() - HIT_MARGIN,
                                path.minY() - HIT_MARGIN,
                                path.minZ() - HIT_MARGIN,
                                path.maxX() + HIT_MARGIN,
                                path.maxY() + HIT_MARGIN,
                                path.maxZ() + HIT_MARGIN),
                        near);
        boolean hitsOwner = isPlayer(flight.ownerId());
        for (int index = 0; index < near.size(); index++) {
            TrackedEntity entity = near.get(index);
            if (flight.mayHit(entity)) {
                return false;
            }
            hitsOwner |= entity.id() == flight.ownerId();
        }
        if (!hitsOwner) {
            flight.mayHaveLeftOwner();
        }
        return true;
    }

    private boolean clearOfPlayer(Flight flight, PossiblePosition from, double x, double y, double z, Box path) {
        if (!isPlayer(flight.ownerId())) {
            return !playerInPath.mayHit(path);
        }
        return !flight.mayHit(flight.ownerId()) || !playerInPath.mayHitOwner(from, x, y, z, path);
    }
}
