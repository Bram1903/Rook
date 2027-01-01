/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.change.prediction.ghost.GhostOutcome;
import ac.rook.core.world.change.prediction.server.ServerBlocks;
import ac.rook.core.world.change.prediction.server.ServerPlacements;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

// placements the player stood on and breaks they moved into, which the server may deny
public final class GhostBlocks {

    private static final double MAX_ABOVE_CELL = 0.5; // FenceBlock and WallBlock collide 1.5 high

    private final ServerPlacements serverPlacements;
    private final List<Prediction> predictions;
    private final PredictedCells cells;
    private int newest = Prediction.NO_SEQUENCE;

    @Getter
    private int endedUpTo = Prediction.NO_SEQUENCE;

    private int lastStoodOn = Prediction.NO_SEQUENCE; // the last denied one since the server's ground
    private boolean onServerGround;
    private double minHeight = Double.POSITIVE_INFINITY;
    private double height;

    @Setter
    private double jumpHeight;

    private boolean cancelled;

    @Getter
    private boolean climbed; // on what the server denied, which a check did not cancel

    @Getter
    private boolean setsBack;

    GhostBlocks(ServerBlocks serverBlocks, List<Prediction> predictions, PredictedCells cells) {
        this.serverPlacements = new ServerPlacements(serverBlocks);
        this.predictions = predictions;
        this.cells = cells;
    }

    public void standOn(AxisAlignedBox underFeet) {
        standOn(
                underFeet.minX(),
                underFeet.minY() - MAX_ABOVE_CELL,
                underFeet.minZ(),
                underFeet.maxX(),
                underFeet.maxY(),
                underFeet.maxZ());
    }

    public void climb(double x, double y, double z) {
        standOn(x, y, z, x, y, z);
    }

    public void swim(AxisAlignedBox box, boolean certain) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            if (prediction.change().anyFluid()
                    && !prediction.cancelled()
                    && prediction
                            .change()
                            .cells()
                            .intersects(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                prediction.use().swimIn();
                if (certain) {
                    movedInto(prediction);
                }
            }
        }
    }

    public void moved(double y, boolean toServerGround) {
        onServerGround = toServerGround;
        height = y;
        minHeight = toServerGround ? y : Math.min(minHeight, y);
        if (toServerGround) {
            lastStoodOn = Prediction.NO_SEQUENCE;
        }
    }

    public int newestOpen() {
        return newest > endedUpTo ? newest : Prediction.NO_SEQUENCE;
    }

    public boolean takeCancelled() {
        if (!cancelled) {
            return false;
        }
        cancelled = false;
        climbed = false;
        setsBack = false;
        newest = Prediction.NO_SEQUENCE;
        for (int index = 0; index < predictions.size(); index++) {
            predictions.get(index).use().clear();
        }
        return true;
    }

    void opened(Prediction prediction) {
        if (prediction.change().mayBeDenied()) {
            prediction.serverBefore(serverPlacements.in(prediction.change().cells()));
        }
    }

    void movedInto(Prediction prediction) {
        prediction.use().moveInto();
        used(prediction);
    }

    void heldBack(Prediction placed) {
        placed.use().holdBack();
        if (placed.use().counts(placed.outcome())) {
            used(placed);
        }
    }

    void ended(Prediction prediction, int acked) {
        endedUpTo = Math.max(endedUpTo, acked);
        if (prediction.change().mayBeDenied() && !prediction.ended() && !serverPlaced(prediction.sequence())) {
            boolean climbs = serverPlacements.unchanged(prediction.change().cells(), prediction.serverBefore())
                    && standsOnAnother(prediction);
            prediction.end(GhostOutcome.DENIED);
            climbed |= climbs;
            cancelled |= climbs || prediction.use().counts(GhostOutcome.DENIED);
        }
    }

    boolean end(Prediction prediction, GhostOutcome outcome) {
        boolean ended = prediction.end(outcome);
        if (ended && prediction.cancelled()) {
            cells.clear();
        }
        if (prediction.use().counts(prediction.outcome())) {
            used(prediction);
        }
        return ended;
    }

    void newLevel() {
        newest = Prediction.NO_SEQUENCE;
        endedUpTo = Prediction.NO_SEQUENCE;
        lastStoodOn = Prediction.NO_SEQUENCE;
        minHeight = Double.POSITIVE_INFINITY;
        cancelled = false;
        climbed = false;
        setsBack = false;
    }

    private void standOn(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            boolean intersects = prediction.change().cells().intersects(minX, minY, minZ, maxX, maxY, maxZ);
            if (intersects && !prediction.cancelled() && prediction.change().mayBeStoodOn()) {
                prediction.use().standOn();
                used(prediction);
            }
        }
    }

    private void used(Prediction prediction) {
        newest = Math.max(newest, prediction.sequence());
        if (prediction.ended()) {
            cancelled = true;
            setsBack |= prediction.outcome().setsBack();
            climbed |= !prediction.outcome().setsBack();
        }
    }

    // one the server denies holds the client up until its ack, a second one would let it climb on
    private boolean standsOnAnother(Prediction denied) {
        if (onServerGround || !denied.use().stoodOn() && !denied.use().mayHaveSwumIn()) {
            return false;
        }
        boolean repeated = lastStoodOn != Prediction.NO_SEQUENCE && lastStoodOn != denied.sequence();
        lastStoodOn = denied.sequence();
        return repeated && (denied.use().stoodOn() || height - minHeight > jumpHeight);
    }

    private boolean serverPlaced(int sequence) {
        for (int index = 0; index < predictions.size(); index++) {
            Prediction prediction = predictions.get(index);
            PredictedChange change = prediction.change();
            if (prediction.sequence() == sequence
                    && change.mayBeDenied()
                    && serverPlacements.placed(change.blocks(), change.cells(), prediction.serverBefore())) {
                return true;
            }
        }
        return false;
    }
}
