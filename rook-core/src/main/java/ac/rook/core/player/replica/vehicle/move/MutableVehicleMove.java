/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move;

import ac.rook.core.player.replica.movement.position.WorldLimit;
import lombok.Getter;

@Getter
final class MutableVehicleMove implements SentVehicleMove {

    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private boolean onGround;
    private boolean sent;
    private boolean putByServer;
    private int vehicle = -1;

    void putByServer(boolean putByServer) {
        this.putByServer = putByServer;
    }

    void offGround() {
        onGround = false;
    }

    void move(int vehicle, double x, double y, double z, float yaw, float pitch, boolean onGround) {
        this.vehicle = vehicle;
        this.x = WorldLimit.horizontal(x);
        this.y = WorldLimit.vertical(y);
        this.z = WorldLimit.horizontal(z);
        this.yaw = yaw;
        this.pitch = pitch;
        this.onGround = onGround;
        sent = true;
    }

    void set(MutableVehicleMove move) {
        continueFrom(move);
        sent = move.sent;
        putByServer = move.putByServer;
    }

    void continueFrom(MutableVehicleMove last) {
        x = last.x;
        y = last.y;
        z = last.z;
        yaw = last.yaw;
        pitch = last.pitch;
        onGround = last.onGround;
        vehicle = last.vehicle;
        sent = false;
        putByServer = false;
    }
}
