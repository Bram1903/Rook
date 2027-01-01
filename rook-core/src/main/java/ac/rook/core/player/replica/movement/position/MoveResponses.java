/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.rotation.ServerRotation;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.clientbound.entity.move.TeleportEntity;

import java.util.ArrayList;
import java.util.List;

// ClientPacketListener.handleRotatePlayer, and through 26.2 handleTeleportEntity for the vehicle the player lost: the
// client sends a move at once, on top of its tick's own, with neither ground nor collision
final class MoveResponses {

    private final Transactions transactions;
    private final List<ServerRotation> rotations = new ArrayList<>();
    private final List<VehicleTeleport> vehicleTeleports = new ArrayList<>();

    MoveResponses(Transactions transactions) {
        this.transactions = transactions;
    }

    void rotated(ServerRotation rotation) {
        rotations.add(rotation);
        transactions.queueToPostPing(rotations::removeFirst);
    }

    void vehicleTeleported(TeleportEntity packet) {
        VehicleTeleport teleport =
                new VehicleTeleport(packet.position(), !packet.relatives().isEmpty());
        vehicleTeleports.add(teleport);
        transactions.queueToPostPing(() -> vehicleTeleports.removeIf(pending -> pending == teleport));
    }

    boolean rotationPending(Rotation rotation) {
        for (int index = 0; index < rotations.size(); index++) {
            if (rotations.get(index).matches(rotation)) {
                return true;
            }
        }
        return false;
    }

    // the client responds to each once, from where it put the player
    boolean takeVehicleTeleport(Vector3d position) {
        for (int index = 0; index < vehicleTeleports.size(); index++) {
            VehicleTeleport pending = vehicleTeleports.get(index);
            if (pending.relative() || pending.position().equals(position)) {
                vehicleTeleports.remove(index);
                return true;
            }
        }
        return false;
    }

    private record VehicleTeleport(Vector3d position, boolean relative) {}
}
