/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle;

import ac.rook.core.player.client.tick.rate.TickRate;
import lombok.Getter;

public final class VehicleSetback {

    private static final int MAX_SEND_TICKS = 20;

    private boolean running;
    private boolean sent;
    private long sentBy;
    private int sends;
    private int vehicle;

    @Getter
    private boolean ignored; // ClientPacketListener.handleMoveVehicle, where the rider does not steer

    public boolean running() {
        return running;
    }

    public boolean running(long nanos) {
        boolean neverSent = !sent && nanos > sentBy;
        running &= !neverSent;
        return running;
    }

    public void start(int vehicle, long nanos) {
        this.vehicle = vehicle;
        running = true;
        sent = false;
        ignored = false;
        sentBy = nanos + MAX_SEND_TICKS * TickRate.DEFAULT_INTERVAL;
    }

    public int sent() {
        sent = true;
        return ++sends;
    }

    public void received(int send, boolean responded) {
        if (running && sent && send == sends) {
            running = false;
            ignored = !responded;
        }
    }

    // the server moves only what the player rides, so the setback of another mount is over
    public void mounted(int vehicle) {
        if (this.vehicle != vehicle) {
            running = false;
            ignored = false;
        }
    }

    public void clearIgnored() {
        ignored = false;
    }
}
