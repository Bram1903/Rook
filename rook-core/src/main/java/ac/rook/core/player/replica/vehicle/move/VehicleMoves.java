/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.move;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.vehicle.move.input.JumpCharge;
import ac.rook.core.player.replica.vehicle.move.input.Paddles;
import ac.rook.core.player.replica.vehicle.move.input.RidingJump;
import ac.rook.core.player.replica.vehicle.move.input.Rowing;
import lombok.Getter;

public final class VehicleMoves {

    private static final int TICKS = 2;

    private final MutableVehicleMove[] ring = new MutableVehicleMove[TICKS];
    private final MutableVehicleMove beforeLast = new MutableVehicleMove();

    @Getter
    private final Paddles paddles = new Paddles();

    @Getter
    private final RidingJump ridingJump = new RidingJump();

    @Getter
    private final JumpCharge jumpCharge = new JumpCharge();

    @Getter
    private final Rowing rowing = new Rowing();

    @Getter
    private final VehicleMoveCount count = new VehicleMoveCount();

    @Getter
    private final VehicleResponses responses;

    @Getter
    private long sent;

    private int current;

    public VehicleMoves(Transactions transactions) {
        this.responses = new VehicleResponses(transactions);

        for (int index = 0; index < TICKS; index++) {
            ring[index] = new MutableVehicleMove();
        }
    }

    public SentVehicleMove current() {
        return ring[current];
    }

    public SentVehicleMove previous() {
        return ring[(current + TICKS - 1) % TICKS];
    }

    public void denyGround() {
        writing().offGround();
    }

    // a cancelled move that vanilla may send stays, as the client is there until its setback
    void removeLast() {
        if (count.overLimit() || responses.wrongPosition()) {
            count.removeLast();
            sent--;
            writing().set(beforeLast);
        }
    }

    void startMove() {
        beforeLast.set(writing());
        count.sent();
        sent++;
    }

    MutableVehicleMove writing() {
        return ring[current];
    }

    void tickEnd() {
        count.tickEnd();
        responses.tickEnd();
        MutableVehicleMove ended = ring[current];
        current = (current + 1) % TICKS;
        ring[current].continueFrom(ended);
    }
}
