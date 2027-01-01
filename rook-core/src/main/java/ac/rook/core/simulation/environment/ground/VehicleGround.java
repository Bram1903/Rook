/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.environment.vehicle.VehicleSize;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.ground.Footprint;
import ac.rook.core.world.collision.ground.GroundQuery;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.protocol.world.entity.EntityType;

final class VehicleGround {

    private final GroundQuery query;
    private final Entities entities;
    private final LavaUnderfoot lavaUnderfoot;
    private final EdgeStep edgeStep;
    private final Footprint startFeet = new Footprint();
    private final Footprint endFeet = new Footprint();
    private final MutableBox startBox = startFeet.box();
    private final MutableBox endBox = endFeet.box();
    private final MutableBox feet = MutableBox.empty();
    private final MutableBox path = MutableBox.empty();

    VehicleGround(GroundQuery query, Entities entities, LavaUnderfoot lavaUnderfoot, EdgeStep edgeStep) {
        this.query = query;
        this.entities = entities;
        this.lavaUnderfoot = lavaUnderfoot;
        this.edgeStep = edgeStep;
    }

    TriState ground(
            TrackedEntity vehicle,
            VehicleSize size,
            Location start,
            boolean startSent,
            Location end,
            double stepHeight) {
        boolean mayStepInAir = start.onGround() && !edgeStep.inAir();
        edgeStep.clear();
        size.box(start, startBox);
        size.box(end, endBox);
        startFeet.exact(startSent);
        endFeet.exact(true);
        TriState blocks = query.groundUnder(startFeet, endFeet);
        if (blocks.isFalse()) {
            blocks = query.steppedOver(startFeet, endFeet, stepHeight, landing -> colliderBelow(vehicle, landing));
        }
        query.feet(startFeet, endFeet, feet);
        boolean entityBelow = colliderBelow(vehicle, feet);
        boolean inLava = EntityType.STRIDER.equals(vehicle.type())
                && (lavaUnderfoot.mayTouch(startBox) || lavaUnderfoot.mayTouch(endBox));
        if (entityBelow || inLava) {
            return blocks.or(TriState.UNKNOWN);
        }
        boolean stepped = blocks.isFalse() && mayStepInAir && edgeStep.ends(startBox, endBox, stepHeight);
        return stepped ? TriState.UNKNOWN : blocks;
    }

    // Shapes.collide takes a fall below its precision as stopped by any collider, one beside the box too. A boat bobs
    // on the water by less, and LivingEntity.aiStep takes such a speed from a living one
    TriState mayRoundFall(TrackedEntity vehicle) {
        double fall = Math.abs(endBox.minY() - startBox.minY());
        if (!vehicle.boatOrMinecart() || fall >= CollisionShapes.PRECISION) {
            return TriState.FALSE;
        }
        path.set(startBox).minmax(endBox).inflate(SentPosition.THRESHOLD);
        return entities.mayCollideBoat(path, vehicle)
                ? TriState.UNKNOWN
                : query.mayCollide(startBox, path).and(TriState.UNKNOWN);
    }

    private boolean colliderBelow(TrackedEntity vehicle, MutableBox feet) {
        return vehicle.boatOrMinecart() ? entities.mayCarryBoat(feet, vehicle) : entities.mayCarry(feet, vehicle);
    }
}
