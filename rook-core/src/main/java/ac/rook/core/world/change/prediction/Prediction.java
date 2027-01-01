/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.ghost.GhostOutcome;
import ac.rook.core.world.change.prediction.ghost.GhostUse;
import ac.rook.protocol.geometry.shape.Box;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.List;

@Getter
public final class Prediction {

    public static final int NO_SEQUENCE = -1;
    public static final long NOT_ACKED = 0;

    private final Box blocks;
    private final int sequence;
    private final PredictedChange change;
    private final int supportSequence;
    private final int replacedBreak;
    private final List<Box> replacedCells;
    private final GhostUse use = new GhostUse();
    private GhostOutcome outcome = GhostOutcome.OPEN;
    private boolean ending;
    private boolean putBack;
    private long ackPing = NOT_ACKED;
    private int endSequence;
    private int touchedBy = NO_SEQUENCE; // the newest click before its own ack that may have changed its shape

    @Setter
    private PossibleBlock @Nullable [] serverBefore;

    @Setter
    private boolean intoPouredFluid;

    Prediction(
            Box blocks,
            int sequence,
            PredictedChange change,
            int supportSequence,
            int replacedBreak,
            List<Box> replacedCells) {
        this.blocks = blocks;
        this.sequence = sequence;
        this.endSequence = sequence;
        this.change = change;
        this.supportSequence = supportSequence;
        this.replacedBreak = replacedBreak;
        this.replacedCells = replacedCells;
    }

    boolean replacesBroken(int x, int y, int z) {
        for (int index = 0; index < replacedCells.size(); index++) {
            if (replacedCells.get(index).contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    boolean dependsOn(int change) {
        return change != NO_SEQUENCE && (sequence == change || replacedBreak == change);
    }

    boolean covers(int x, int y, int z) {
        return !cancelled() && blocks.contains(x, y, z);
    }

    boolean setsAt(int x, int y, int z) {
        return !cancelled() && change.setsAt(x, y, z);
    }

    boolean placesAt(int x, int y, int z) {
        return !cancelled() && change.placesAt(x, y, z);
    }

    // whether the block was wet when it was broken, whatever the server sent there since
    boolean mayLeaveWater() {
        return change.broken()
                && serverBefore != null
                && serverBefore[0]
                        .matches(state -> !state.fluidState().isEmpty())
                        .canBeTrue();
    }

    boolean end(GhostOutcome ending) {
        boolean later = ending.compareTo(outcome) > 0;
        outcome = later ? ending : outcome;
        return later;
    }

    boolean ended() {
        return outcome != GhostOutcome.OPEN;
    }

    boolean cancelled() {
        return outcome == GhostOutcome.CANCELLED;
    }

    void ackSent(long ping) {
        if (ackPing == NOT_ACKED) {
            ackPing = ping;
        }
    }

    // BlockStatePredictionHandler.endPredictionsUpTo
    boolean endsAt(int acked) {
        return endSequence <= acked;
    }

    void touch(Prediction newer) {
        if (!hasStayed()
                && change.mayUpdateShape()
                && newer.blocks.intersects(change.cells())
                && !newer.placesSameAs(this)) {
            touchedBy = newer.sequence;
        }
    }

    // BlockStatePredictionHandler.retainKnownServerState, a block stays until the newest click that changed it is acked
    boolean mayStayAfter(int acked) {
        return !cancelled() && !hasStayed() && touchedBy > acked;
    }

    void stay() {
        endSequence = touchedBy;
        ending = false;
        putBack = false;
    }

    boolean hasStayed() {
        return endSequence != sequence;
    }

    private boolean placesSameAs(Prediction other) {
        return change.cells().equals(other.change.cells()) && change.blocks().equals(other.change.blocks());
    }

    // ClientLevel.handleBlockChangedAck puts the player back once
    boolean mayPutBack() {
        return ending && !putBack;
    }

    void putBack() {
        putBack = true;
    }

    boolean hasPutBack() {
        return putBack;
    }

    boolean startEnding() {
        boolean started = !ending;
        ending = true;
        return started;
    }
}
