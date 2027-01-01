/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.player.action.block.dig.progress.BreakProgress;
import ac.rook.core.state.TriState;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

@Getter
public final class Dig {

    public static final long NEVER = Long.MIN_VALUE / 2;

    public static final int DESTROY_DELAY = 5; // MultiPlayerGameMode.continueDestroyBlock

    private final UnsentBreak unsent = new UnsentBreak();
    private final BreakActions actions = new BreakActions();

    private final DigPosition position = new DigPosition();
    private final RepeatedDig repeated = new RepeatedDig();
    private final InterruptedDig interrupted = new InterruptedDig();
    private final UnstartedDig unstarted = new UnstartedDig();

    @Getter(AccessLevel.NONE)
    private final BreakProgress progress = new BreakProgress();

    @Getter(AccessLevel.NONE)
    private final BreakProgress progressBeforeTick = new BreakProgress();

    private boolean digging;
    private int startSequence;
    private long startTick = NEVER;
    private long finishTick = NEVER;
    private long changeTick = NEVER;
    private boolean mayBreakInstantly;
    private boolean brokeInstantly;
    private boolean startSeen;
    private @Nullable DigReason unknown;
    private TriState sameItem = TriState.UNKNOWN;
    private boolean switchedItem;
    private int delay;
    private boolean delayed;

    @Getter(AccessLevel.NONE)
    private boolean idle;

    private long endedTick = -1;

    public void start(int x, int y, int z, int sequence, long tick) {
        position.set(x, y, z);
        startSequence = sequence;
        changeTick = tick;
        brokeInstantly = false;
        startSeen = true;
        progress.clear();
        begin(tick);
    }

    boolean runs() {
        return digging && !mayBreakInstantly;
    }

    boolean inDelay(long tick) {
        return tick <= finishTick + DESTROY_DELAY;
    }

    // MultiPlayerGameMode.continueDestroyBlock goes on with the last block it was on, whether a break of it runs or not
    boolean mayContinueUnstarted(long tick) {
        return !runs() && changeTick < tick && delay == 0 && actions.swungToBreak();
    }

    boolean continuesInterrupted() {
        return mayBreakInstantly && interrupted.present();
    }

    // of two starts on the same block, it finishes the last where that one may not have broken it at once
    boolean finishesInterrupted(int atX, int atY, int atZ) {
        boolean finishesLast = isAt(atX, atY, atZ) && !brokeInstantly;
        return mayBreakInstantly && !finishesLast && interrupted.isAt(atX, atY, atZ);
    }

    public void resume(BreakProgress before) {
        startSeen = false;
        progress.set(before);
        begin(changeTick + 1);
    }

    private void begin(long tick) {
        digging = true;
        idle = false;
        startTick = tick;
        mayBreakInstantly = false;
        unknown = null;
        sameItem = TriState.UNKNOWN;
        switchedItem = false;
    }

    public void restoreInterrupted() {
        position.set(interrupted.position());
        changeTick = interrupted.tick();
    }

    public void add(float tickProgress, long tick) {
        progress.add(tickProgress, inDelay(tick));
        if (tick == startTick && (tickProgress >= 1.0F || unknown != null)) {
            mayBreakInstantly = true;
        }
    }

    // MultiPlayerGameMode.continueDestroyBlock starts over with another item, once its delay is over
    public void switchItem(long tick) {
        switchedItem |= !inDelay(tick) && !unsent.mayBeInDelay();
    }

    // Minecraft.continueAttack goes on with the block it looks at alone, so a swing at anything else adds nothing
    public void swungAway() {
        progress.set(progressBeforeTick);
    }

    void beforeTick() {
        progressBeforeTick.set(progress);
    }

    void breakWithUnsentSlot() {
        mayBreakInstantly = true;
        unsent.targetUnknown();
    }

    public void breakInstantly() {
        brokeInstantly = true;
    }

    public void delay() {
        unsent.delay();
        delay = DESTROY_DELAY;
    }

    public void unknown(DigReason reason) {
        if (unknown == null) {
            unknown = reason;
        }
    }

    public void end(long tick) {
        digging = false;
        unstarted.clear();
        changeTick = tick;
    }

    // MultiPlayerGameMode.stopDestroyBlock, of a client that sent no abort
    public void endIdle(long tick) {
        if (idle) {
            end(tick);
        }
    }

    public void finish(long tick, TriState sameItem) {
        end(tick);
        mayBreakInstantly = false;
        finishTick = tick;
        this.sameItem = sameItem;
    }

    public void finishUnseen(long tick) {
        finish(tick, TriState.UNKNOWN);
        unknown = DigReason.START_NOT_SEEN;
    }

    public void tickEnd(long tick) {
        endedTick = tick;
        countDelay(finishTick == tick);
        idle |= runs() && startTick < tick && !actions.swungToBreak();
        actions.tickEnd();
    }

    private void countDelay(boolean finished) {
        delayed = finished || unsent.mayBeInDelay();
        if (runs()) {
            countUnsentDelay();
        }
        if (finished) {
            delay = DESTROY_DELAY;
        } else if (delay > 0 && actions.swungToBreak()) {
            delay--;
        }
    }

    // Minecraft.startAttack swings for its start, and Minecraft.continueAttack a second time behind it. One swing is
    // from continueDestroyBlock, which sends a start only once the delay is over
    private void countUnsentDelay() {
        if (startTick == endedTick && actions.swungOnce()) {
            unsent.endDelay();
        } else if (actions.certainlySwung()) {
            unsent.swingsOverDelay(1);
        }
    }

    // MultiPlayerGameMode.continueDestroyBlock breaks the block at a progress of 1
    public boolean finishedEarly() {
        return finishDecided() && progress.withoutDelay() < 1.0F;
    }

    private boolean finishDecided() {
        return finishedThisTick() && unknown == null;
    }

    public boolean finishedInDelay() {
        return finishDecided() && progress.value() < 1.0F && progress.withoutDelay() >= 1.0F;
    }

    // MultiPlayerGameMode.startDestroyBlock breaks the block at once, or leaves it for the same tick's
    // continueDestroyBlock to add the progress that was too little for that
    public boolean finishedAtStart() {
        return finishedThisTick() && startSeen && startTick == finishTick;
    }

    public boolean startedToBreak() {
        return runs() && startSeen && startTick == endedTick;
    }

    public boolean brokeInstantly() {
        return brokeInstantly && startTick == endedTick;
    }

    public boolean switchedItem() {
        return finishDecided() && (sameItem.isFalse() || switchedItem);
    }

    public boolean finishedThisTick() {
        return finishTick == endedTick;
    }

    public boolean runsThroughTick() {
        return digging && changeTick < endedTick;
    }

    public boolean certainlyRunsThroughTick() {
        return runsThroughTick() && !mayBreakInstantly && unknown == null;
    }

    public boolean runningSince(long tick) {
        return runs() && startTick <= tick;
    }

    public boolean finishedUnstarted(long tick) {
        return finishTick == tick && unknown == DigReason.START_NOT_SEEN;
    }

    // MultiPlayerGameMode.continueDestroyBlock swings at whatever it looks at while it counts destroyDelay down, which
    // it does only while the key is held
    public boolean mayBeInDelay() {
        return delayed;
    }

    public float progress() {
        return progress.value();
    }

    void copyProgress(BreakProgress into) {
        into.set(progress);
    }

    public long ticks() {
        return finishTick - startTick + 1;
    }

    public String block() {
        return position.toString();
    }

    public String details() {
        return String.format(Locale.ROOT, "%s after %d ticks, progress %.3f", block(), ticks(), progress());
    }

    public boolean isAt(int atX, int atY, int atZ) {
        return position.isAt(atX, atY, atZ);
    }

    public int x() {
        return position.x();
    }

    public int y() {
        return position.y();
    }

    public int z() {
        return position.z();
    }
}
