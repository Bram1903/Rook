/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.tracker;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.riding.MountGround;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PositionCodec;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.core.player.replica.vehicle.mount.Steering;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.clientbound.entity.move.AddEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.move.EntityPositionSync;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityDelta;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityPosition;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityPositionRotation;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveEntityRotation;
import ac.rook.protocol.packet.play.clientbound.entity.move.MoveMinecartAlongTrack;
import ac.rook.protocol.packet.play.clientbound.entity.move.ProjectilePower;
import ac.rook.protocol.packet.play.clientbound.entity.move.SetEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.move.TeleportEntity;
import ac.rook.protocol.world.entity.movement.MinecartStep;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class EntityMoveTracker {

    private final Entities entities;
    private final Steering steering;
    private final PlayerContext playerContext;
    private final PossiblePosition trackStep = new PossiblePosition();

    public EntityMoveTracker(Entities entities, Steering steering, PlayerContext playerContext) {
        this.entities = entities;
        this.steering = steering;
        this.playerContext = playerContext;
    }

    public void moveEntityPosition(MoveEntityPosition packet, AfterContext context) {
        moveEntity(packet, null, context);
    }

    public void moveEntityPositionRotation(MoveEntityPositionRotation packet, AfterContext context) {
        moveEntity(packet, packet.rotation(), context);
    }

    private void moveEntity(MoveEntityDelta packet, @Nullable Rotation rotation, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity == null) {
            return;
        }
        PositionCodec codec = entity.position().codec();
        EntityUpdate update = packet.steps().isEmpty()
                ? codec.move(packet.deltaX(), packet.deltaY(), packet.deltaZ(), rotation, ping(), tick())
                : codec.move(packet.steps(), packet.startImmediately(), rotation, ping(), tick());
        move(entity, update, packet.onGround());
    }

    // ClientPacketListener.handleMoveEntity, handleEntityPositionSync: nothing of what the player drives
    private void move(TrackedEntity entity, EntityUpdate update, boolean onGround) {
        MountGround ground = entity.ground();
        if (entity.drivenOnServer(steering)) {
            boolean certainlySteered = entity.steeredOnServer(steering);
            if (ground != null) {
                ground.driven(onGround, certainlySteered);
            }
            if (!certainlySteered) {
                entity.position().updateDriven(update, entity.heldRod(steering));
            }
        } else {
            if (ground != null) {
                ground.moved(onGround, entity.riding().mayBeDrivenOnArrival());
            }
            entity.position().update(update);
        }
    }

    private int ping() {
        return playerContext.ping();
    }

    private int tick() {
        return playerContext.tick();
    }

    public void moveEntityRotation(MoveEntityRotation packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity != null) {
            move(entity, new EntityUpdate.Rotate(packet.rotation(), ping(), tick()), packet.onGround());
        }
    }

    public void entityPositionSync(EntityPositionSync packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity == null) {
            return;
        }
        SteppedPath path = SteppedPath.of(packet.steps(), packet.startImmediately());
        double x = path != null ? path.endX() : packet.x();
        double y = path != null ? path.endY() : packet.y();
        double z = path != null ? path.endZ() : packet.z();
        entity.position().codec().setBase(x, y, z);
        move(entity, new EntityUpdate.Sync(x, y, z, path, packet.rotation(), ping(), tick()), packet.onGround());
    }

    public void teleportEntity(TeleportEntity packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity == null) {
            return;
        }
        EntityUpdate.Teleport teleport = new EntityUpdate.Teleport(
                packet.x(), packet.y(), packet.z(), packet.relatives(), packet.rotation(), ping(), tick());
        if (entity.ground() != null) {
            entity.ground().sent(packet.onGround());
        }
        entity.position().update(teleport);
    }

    public void setEntityMotion(SetEntityMotion packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity == null) {
            return;
        }
        entity.position().motionSent(packet.motionX(), packet.motionY(), packet.motionZ());
        if (entity.position().flies()) {
            entity.position()
                    .update(new EntityUpdate.Motion(
                            packet.motionX(), packet.motionY(), packet.motionZ(), false, ping(), tick()));
        }
    }

    public void addEntityMotion(AddEntityMotion packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity != null && entity.position().flies()) {
            entity.position()
                    .update(new EntityUpdate.Motion(
                            packet.impulseX(), packet.impulseY(), packet.impulseZ(), true, ping(), tick()));
        }
    }

    public void projectilePower(ProjectilePower packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity != null && entity.position().flies()) {
            entity.position().update(new EntityUpdate.Power(packet.accelerationPower(), ping(), tick()));
        }
    }

    public void moveMinecartAlongTrack(MoveMinecartAlongTrack packet, AfterContext context) {
        TrackedEntity entity = entities.entity(packet.entityId(), context);
        if (entity == null) {
            return;
        }
        InterpolatedTypes types = playerContext.interpolatedTypes();
        if (types.followsTrack(entity.type())) {
            entity.position().update(EntityUpdate.MinecartSteps.of(packet.steps(), ping(), tick()));
            return;
        }
        if (!types.modelled(entity.type())) {
            placeAlongTrack(entity, packet.steps());
        }
    }

    private void placeAlongTrack(TrackedEntity entity, List<MinecartStep> steps) {
        for (MinecartStep step : steps) {
            Vector3d at = step.position();
            entity.position().placeWithin(trackStep.set(at.x(), at.y(), at.z()));
        }
    }
}
