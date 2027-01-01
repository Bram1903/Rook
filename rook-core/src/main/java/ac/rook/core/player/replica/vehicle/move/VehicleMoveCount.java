/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move;

// the vehicle moves of a tick. LocalPlayer.tick sends one, and ClientPacketListener.handleMoveVehicle and
// handleTeleportEntity one more at once for each time the server moves the vehicle
public final class VehicleMoveCount {

    private static final int MOVES_PER_TICK = 1;

    private int moves;
    private int pending;
    private int responsesLeft;

    public boolean overLimit() {
        return moves > MOVES_PER_TICK + responsesLeft;
    }

    public boolean respondedThisTick() {
        return moves > MOVES_PER_TICK;
    }

    public void serverMoved() {
        pending++;
        responsesLeft++;
    }

    public void serverMoveReceived() {
        pending--;
    }

    void sent() {
        moves++;
    }

    void removeLast() {
        moves--;
    }

    void tickEnd() {
        int responses = Math.max(0, moves - MOVES_PER_TICK);
        responsesLeft = Math.min(Math.max(0, responsesLeft - responses), pending);
        moves = 0;
    }
}
