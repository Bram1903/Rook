/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.change.prediction.Prediction;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockChangedAck;
import ac.rook.protocol.user.pipeline.Position;

// ServerGamePacketListenerImpl.ackBlockChangesUpTo, for the packets the server never gets
public final class BlockAcks {

    private static final int OVERDUE_TICKS = 10; // more than the server needs to run a packet and acknowledge it

    private final RookPlayer player;
    private final Predictions predictions;
    private final BlockChangedAck ack;
    private boolean sentThisTick;
    private int waiting = Prediction.NO_SEQUENCE;
    private int waitedTick = Prediction.NO_SEQUENCE; // the newest that already waited at the last server tick end
    private int ticksToOverdue = OVERDUE_TICKS;
    private int overdue = Prediction.NO_SEQUENCE;

    BlockAcks(RookPlayer player, Predictions predictions, RookProtocol rookProtocol) {
        this.player = player;
        this.predictions = predictions;
        this.ack = rookProtocol.packet(Play.Clientbound.BLOCK_CHANGED_ACK);
    }

    // the first of a server tick goes out at once, and one more at its end acknowledges the rest. An ack ends older
    // clicks as well, so it waits a whole tick for one of those that the server may still have to run
    public void ackUpTo(int sequence) {
        if (sentThisTick || olderUnacked(sequence)) {
            waiting = Math.max(waiting, sequence);
        } else {
            send(sequence);
        }
    }

    private boolean olderUnacked(int sequence) {
        return predictions.unacked(sequence - 1);
    }

    private void send(int sequence) {
        sentThisTick = true;
        ack.sequence(sequence);
        player.user().send(ack, Position.CLIENT);
    }

    void serverTickEnd() {
        sentThisTick = false;
        ackWaiting();
        if (--ticksToOverdue == 0) {
            ticksToOverdue = OVERDUE_TICKS;
            ackOverdue();
        }
    }

    private void ackWaiting() {
        int ready = olderUnacked(waiting) ? waitedTick : waiting;
        if (ready != Prediction.NO_SEQUENCE) {
            send(ready);
        }
        if (ready == waiting) {
            waiting = Prediction.NO_SEQUENCE;
        }
        waitedTick = waiting;
    }

    // Paper acknowledges no use past its limit, and the client then keeps the block it placed
    private void ackOverdue() {
        if (predictions.unacked(overdue)) {
            send(overdue);
        }
        overdue = predictions.newestSequence();
    }

    void newLevel() {
        waiting = Prediction.NO_SEQUENCE;
        waitedTick = Prediction.NO_SEQUENCE;
        overdue = Prediction.NO_SEQUENCE;
    }
}
