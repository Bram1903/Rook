/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.replica.movement.input.Keys;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.player.replica.vehicle.mount.Steering;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.play.serverbound.vehicle.PaddleBoat;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.world.entity.player.input.Input;

public final class VehicleMoveTracker {

    private static final int NO_VEHICLE = -1;

    private final VehicleMoves moves;
    private final Vehicle vehicle;
    private final Keys keys;
    private final Steering steering;

    public VehicleMoveTracker(VehicleMoves moves, Vehicle vehicle, Keys keys, Steering steering) {
        this.moves = moves;
        this.vehicle = vehicle;
        this.keys = keys;
        this.steering = steering;
    }

    public void moveVehicle(ServerboundMoveVehicle packet) {
        vehicle.confirmByClient(false);
        moves.startMove();
        boolean ownMove = moves.responses().rotated(); // LocalPlayer.tick sends the rotation first, a response has none
        moves.responses().moved(packet.x(), packet.y(), packet.z());
        boolean putByServer = !ownMove && vehicle.updates().confirmMove(packet.x(), packet.y(), packet.z());
        Rotation rotation = packet.rotation();
        TrackedEntity root = vehicle.moved();
        moves.writing()
                .move(
                        root != null ? root.id() : NO_VEHICLE,
                        packet.x(),
                        packet.y(),
                        packet.z(),
                        rotation.yaw(),
                        rotation.pitch(),
                        packet.onGround());
        moves.writing().putByServer(putByServer);
        if (root != null) {
            if (putByServer) {
                root.position().ridden().putByServer(moves.current());
            }
            root.riding().moveCancelled(false);
        }
    }

    // the server has a vehicle where it put it without the reply too
    public void moveCancelled() {
        TrackedEntity root = vehicle.moved();
        if (root != null && !moves.current().putByServer()) {
            root.riding().moveCancelled(true);
        }
    }

    public void removeLast() {
        moves.removeLast();
    }

    public void paddleBoat(PaddleBoat packet, long tick) {
        moves.paddles().sent(packet.left(), packet.right(), tick);
    }

    public void playerCommand(PlayerCommand packet, long tick) {
        if (PlayerCommand.Action.START_RIDING_JUMP.equals(packet.action())) {
            moves.ridingJump().sent(packet.data(), tick);
            moves.jumpCharge().sent(packet.data());
        }
    }

    // whether LocalPlayer.rideTick ran and read the keys
    public void tickEnd(boolean ridden) {
        moves.rowing().tickEnd(vehicle, ridden);
        moves.jumpCharge().tickEnd(keys.down(Input::jump).canBeTrue(), steering.canJump());
        moves.tickEnd();
    }
}
