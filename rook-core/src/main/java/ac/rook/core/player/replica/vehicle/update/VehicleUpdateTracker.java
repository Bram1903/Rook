/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.update;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.fishing.CastHook;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.clientbound.entity.move.AddEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.move.ClientboundMoveVehicle;
import ac.rook.protocol.packet.play.clientbound.entity.move.SetEntityMotion;
import ac.rook.protocol.packet.play.clientbound.entity.move.TeleportEntity;
import org.jspecify.annotations.Nullable;

public final class VehicleUpdateTracker {

    private static final Vector3d BUBBLE_COLUMN_LAUNCH = Vector3d.of(0.0, 0.6, 0.0);
    private static final Vector3d BUBBLE_COLUMN_SINK = Vector3d.of(0.0, -0.7, 0.0); // handleBubbleColumnEffect

    private final RookPlayer player;
    private final Vehicle vehicle;
    private final VehicleUpdates updates;

    public VehicleUpdateTracker(RookPlayer player) {
        this.player = player;
        this.vehicle = player.vehicle();
        this.updates = vehicle.updates();
    }

    public void setEntityMotion(SetEntityMotion packet, AfterContext context) {
        if (reachesVehicle(packet.entityId(), context)) {
            updates.add(VehicleUpdate.setMotion(packet.entityId(), packet.motion()));
        }
    }

    public void addEntityMotion(AddEntityMotion packet, AfterContext context) {
        if (reachesVehicle(packet.entityId(), context)) {
            updates.add(VehicleUpdate.addMotion(packet.entityId(), packet.impulse()));
        }
    }

    public void teleportEntity(TeleportEntity packet, AfterContext context) {
        if (reachesVehicle(packet.entityId(), context)) {
            serverMoved();
            vehicle.moves().responses().serverTeleported();
            updates.add(
                    VehicleUpdate.teleport(packet.entityId(), packet.position(), packet.motion(), packet.relatives()));
        }
    }

    public void entityEvent(EntityEvent packet, AfterContext context) {
        if (!context.cancelled() && EntityEvent.Type.RAVAGER_ROARED.equals(packet.event())) {
            roaredBy(player.entities().entity(packet.entityId()));
            return;
        }
        if (!reachesVehicle(packet.entityId(), context)) {
            return;
        }
        if (EntityEvent.Type.BOAT_LAUNCH.equals(packet.event())) {
            updates.add(VehicleUpdate.launch(packet.entityId(), BUBBLE_COLUMN_LAUNCH));
        } else if (EntityEvent.Type.BOAT_SINK.equals(packet.event())) {
            updates.add(VehicleUpdate.addMotion(packet.entityId(), BUBBLE_COLUMN_SINK));
        }
    }

    // Ravager.applyRoarKnockbackClient
    private void roaredBy(@Nullable TrackedEntity ravager) {
        TrackedEntity newest = vehicle.newest();
        if (newest != null) {
            updates.add(VehicleUpdate.ravagerRoar(newest.id(), ravager));
        }
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity ridden = vehicle.possible(index);
            if (ridden != null && ridden != newest) {
                updates.add(VehicleUpdate.ravagerRoar(ridden.id(), ravager));
            }
        }
    }

    public void pulledByHook(int pulled, CastHook hook, @Nullable TrackedEntity angler) {
        updates.add(VehicleUpdate.hookPull(pulled, hook, angler));
    }

    public void moveVehicle(ClientboundMoveVehicle packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        serverMoved();
        vehicle.moves().responses().serverMoved(packet.position());
        TrackedEntity root = vehicle.newest();
        if (root != null) {
            VehicleUpdate move = VehicleUpdate.move(root.id(), packet.position(), packet.rotation());
            updates.add(move);
            int send = vehicle.setback().sent();
            player.queueToPostPing(() -> vehicle.setback().received(send, move.responded()));
        }
    }

    public void tickEnd() {
        updates.removeApplied();
    }

    private void serverMoved() {
        vehicle.moves().count().serverMoved();
        player.queueToPostPing(vehicle.moves().count()::serverMoveReceived);
    }

    private boolean reachesVehicle(int entity, AfterContext context) {
        return !context.cancelled() && vehicle.mayReceive(entity);
    }
}
