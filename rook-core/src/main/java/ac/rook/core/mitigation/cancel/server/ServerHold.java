/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel.server;

import ac.rook.protocol.event.packet.Hold;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.function.LongPredicate;

// a packet that is not the client's, such as one a plugin wrote, is never held or cancelled
public final class ServerHold {

    @Getter
    private final WaitingTicks waiting = new WaitingTicks();

    private final LongPredicate cancelFromHold = this::cancelFromHold;
    private @Nullable Hold hold;

    public void arrived(ServerboundPacket packet, ListenContext context) {
        if (waiting.empty() || context.origin() != Origin.CLIENT) {
            return;
        }
        long serial = context.serial();
        waiting.cancelFinished(serial, cancelFromHold);
        if (waiting.finishHolds(serial) && holding()) {
            hold.release();
        }
        if (waiting.removeCancelled(serial)) {
            context.cancel();
        }
        if (waiting.removeClearedGround(serial)) {
            clearGround(packet);
        }
        if (waiting.started(serial) && !holding()) {
            hold = context.hold();
        }
    }

    private boolean cancelFromHold(long serial) {
        return hold != null && hold.cancel(serial);
    }

    private boolean holding() {
        return hold != null && hold.active();
    }

    // the packet that takes the client out of play lets everything held go on ahead of it, so only what is cancelled is
    // Rook's
    public void leavePlay(ListenContext context) {
        if (waiting.empty()) {
            return;
        }
        long serial = context.serial();
        waiting.cancelFinished(serial, cancelFromHold);
        waiting.clear();
    }

    private static void clearGround(ServerboundPacket packet) {
        switch (packet) {
            case MovePlayer move -> move.onGround(false);
            case ServerboundMoveVehicle move -> move.onGround(false);
            default -> {}
        }
    }
}
