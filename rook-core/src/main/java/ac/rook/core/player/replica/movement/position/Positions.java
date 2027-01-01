/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class Positions {

    public static final int REMINDER_TICKS = 20; // LocalPlayer.positionReminder

    private static final float NEW_PLAYER_YAW = -180.0F; // ClientPacketListener.handleLogin
    private static final int TICKS = 2;
    private static final int MOVES_PER_TICK = 1; // LocalPlayer.sendPosition

    private final MutablePosition[] ring = new MutablePosition[TICKS];

    @Getter
    private final LastStatus lastStatus = new LastStatus();

    private int current;

    @Getter
    private TriState moveFromTick = TriState.UNKNOWN;

    private int ticksWithoutPosition = REMINDER_TICKS;

    @Getter
    private int movesThisTick;

    @Getter
    private double maxFallDistance;

    public Positions() {
        for (int index = 0; index < TICKS; index++) {
            ring[index] = new MutablePosition();
            ring[index].newPlayer(NEW_PLAYER_YAW);
        }
    }

    public SentPosition current() {
        return ring[current];
    }

    public SentPosition previous() {
        return ring[(current + TICKS - 1) % TICKS];
    }

    public double startX() {
        SentPosition accepted = acceptedStart();
        return accepted != null ? accepted.acceptedX() : previous().x();
    }

    public double startY() {
        SentPosition accepted = acceptedStart();
        return accepted != null ? accepted.acceptedY() : previous().y();
    }

    public double startZ() {
        SentPosition accepted = acceptedStart();
        return accepted != null ? accepted.acceptedZ() : previous().z();
    }

    // whether the client was exactly there, and no teleport or tick without a position lies between
    public boolean startSent() {
        return acceptedStart() == null && previous().positionSent();
    }

    public boolean movedEnough() {
        MutablePosition sent = ring[current];
        return ring[(current + TICKS - 1) % TICKS].movedEnough(sent.lastSentX(), sent.lastSentY(), sent.lastSentZ());
    }

    public boolean moveOverLimit() {
        return moveFromTick.isTrue() && movesThisTick > MOVES_PER_TICK;
    }

    public boolean reminderDue() {
        return ticksSincePosition() >= REMINDER_TICKS;
    }

    public int ticksSincePosition() {
        return ticksWithoutPosition + 1;
    }

    // LocalPlayer goes on from where it sent, wherever the denied move starts for Rook
    public void deniedMovement(Area into) {
        MutablePosition previous = ring[(current + TICKS - 1) % TICKS];
        into.set(
                previous.lastSentX() - previous.x(),
                previous.lastSentY() - previous.y(),
                previous.lastSentZ() - previous.z());
    }

    public void denyGround() {
        writing().offGround();
    }

    public void denyPosition(Location start) {
        writing().stayAt(start.x(), start.y(), start.z());
    }

    public void standOnGround() {
        writing().flags(true, current().horizontalCollision());
    }

    public void useLastStatus() {
        lastStatus.applyTo(writing());
    }

    public MutablePosition writing() {
        return ring[current];
    }

    public void moveFromTick(TriState fromTick) {
        moveFromTick = fromTick;
        if (fromTick.isTrue()) {
            movesThisTick++;
        }
    }

    public void tickEnd() {
        MutablePosition ended = ring[current];
        ticksWithoutPosition = ended.positionSent() ? 0 : Math.min(ticksWithoutPosition + 1, REMINDER_TICKS);
        movesThisTick = 0;
        maxFallDistance =
                ended.onGround() ? 0.0 : maxFallDistance + Math.max(previous().y() - ended.y(), 0.0);
        current = (current + 1) % TICKS;
        ring[current].continueFrom(ended);
    }

    public void newPlayer() {
        for (int index = 0; index < TICKS; index++) {
            ring[index].newPlayer(NEW_PLAYER_YAW);
        }
    }

    // LocalPlayer.xLast is zero in a new player, so it sends its first position wherever it is
    void respawned() {
        ticksWithoutPosition = REMINDER_TICKS;
    }

    private @Nullable SentPosition acceptedStart() {
        if (current().teleported()) {
            return current();
        }
        return previous().atAcceptedPosition() ? previous() : null;
    }
}
