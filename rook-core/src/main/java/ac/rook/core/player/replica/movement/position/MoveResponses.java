/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.rotation.ServerRotation;
import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// ClientPacketListener.handleRotatePlayer, and through 26.2 handleTeleportEntity for the vehicle the player lost: the
// client sends a move at once, on top of its tick's own, with neither ground nor collision
final class MoveResponses {

    private final Transactions transactions;
    private final List<ServerRotation> rotations = new ArrayList<>();
    private final List<Teleport> vehicleTeleports = new ArrayList<>();

    MoveResponses(Transactions transactions) {
        this.transactions = transactions;
    }

    void rotated(ServerRotation rotation) {
        rotations.add(rotation);
        transactions.queueToPostPing(rotations::removeFirst);
    }

    void vehicleTeleported(Teleport teleport) {
        transactions.queueToPrePing(() -> vehicleTeleports.add(teleport));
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
    @Nullable
    Teleport takeVehicleTeleport(Vector3d position, Rotation rotation, Vector3d from) {
        for (int index = 0; index < vehicleTeleports.size(); index++) {
            Teleport pending = vehicleTeleports.get(index);
            if (pending.applyTo(from).equals(position)
                    && pending.serverRotation().matches(rotation)) {
                return vehicleTeleports.remove(index);
            }
        }
        return null;
    }
}
