/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.progress.BreakProgress;
import ac.rook.core.player.action.block.dig.progress.DigProgress;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.core.player.replica.inventory.click.ScreenClick;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.core.world.change.prediction.ghost.GhostOutcome;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;

public final class DigTracker {

    private final RookPlayer player;
    private final Dig dig;
    private final DigProgress progress;
    private final boolean attackKeyPunches;
    private final boolean attackDelaysBreaks;
    private final boolean teleportAborts;
    private int instantSlots;
    private boolean sentSlot; // behind the start, as MultiPlayerGameMode.continueDestroyBlock does
    private boolean attacked;
    private boolean finishing;
    private TriState finishSameItem = TriState.UNKNOWN;
    private long abortTick = Dig.NEVER;
    private long teleportTick = Dig.NEVER;

    public DigTracker(RookPlayer player) {
        this.player = player;
        this.dig = player.dig();
        this.progress = new DigProgress(player);
        this.attackKeyPunches = player.user().protocol().isAtLeast(Release.V26_3);
        this.attackDelaysBreaks = player.user().protocol().isAtLeast(Release.V26_3);
        this.teleportAborts = player.user().protocol().isAtLeast(Release.V26_3);
    }

    public void playerAction(PlayerAction packet) {
        endUnsentSlot();
        PlayerAction.Action action = packet.action();
        long tick = player.ticks().count() + 1;
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action)) {
            if (dig.digging() && dig.startTick() == tick) {
                addProgress(tick);
            }
            boolean sameItem = progress.sameItem().isTrue() && !mayNotBreak(tick);
            dig.repeated().compareStart(dig, packet.x(), packet.y(), packet.z(), packet.direction(), sameItem);
            start(packet.x(), packet.y(), packet.z(), packet.sequence(), tick);
        } else if (PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action)) {
            finish(packet.x(), packet.y(), packet.z(), tick);
        } else if (PlayerAction.Action.ABORT_DESTROY_BLOCK.equals(action)) {
            abort(packet.x(), packet.y(), packet.z(), tick);
            dig.unsent().target(packet.x(), packet.y(), packet.z());
        } else if (PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action)) {
            dig.repeated().compareChange(dig, packet.x(), packet.y(), packet.z(), packet.direction(), tick);
            dig.actions().action();
        } else if (PlayerActions.drops(action)) {
            drop();
        }
    }

    // DebugStickItem.canDestroyBlock, which leaves a block that breaks at once to the next click
    private boolean mayNotBreak(long tick) {
        return dig.startTick() == tick && progress.mayHoldDebugStick();
    }

    private void start(int x, int y, int z, int sequence, long tick) {
        endUnsentSlot();
        if (abortTick != tick && !dig.mayBreakInstantly()) {
            dig.interrupted().stop(dig);
            progress.interrupt();
        }
        dig.start(x, y, z, sequence, tick);
        finishing = false;
        sentSlot = false;
        dig.actions().action();
        if (!breaksByProgress()) {
            dig.delay();
        }
        progress.start(dig);
        if (!progress.blockKnown()) {
            dig.unknown(DigReason.BLOCK_NOT_CERTAIN);
        }
    }

    private void addProgress(long tick) {
        boolean startTick = dig.startTick() == tick;
        if (startTick) {
            progress.addSelected();
        } else if (progress.sameItem().isFalse()) {
            dig.switchItem(tick);
        }
        progress.updateBlock(dig);
        if (!breaksByProgress()) {
            dig.unknown(DigReason.GAME_MODE);
        }
        dig.add(progress.ofThisTick(), tick);
        if (startTick && breaksByProgress() && progress.breaksInstantly()) {
            dig.breakInstantly();
        }
        if (startTick && dig.mayBreakInstantly()) {
            dig.unsent().targetUnknown();
        } else if (startTick) {
            dig.unsent().target(dig.x(), dig.y(), dig.z());
            instantSlots = sentSlot || !breaksByProgress() ? 0 : progress.instantSlots();
            if (instantSlots == 0) {
                breakOverTime();
            }
        }
    }

    public void cancelled(PlayerAction packet) {
        dig.unsent().target(packet.x(), packet.y(), packet.z());
        if (!PlayerAction.Action.STOP_DESTROY_BLOCK.equals(packet.action())) {
            return;
        }
        dig.unsent().delay();
        if (!finishing && dig.isAt(packet.x(), packet.y(), packet.z())) {
            dig.end(player.ticks().count() + 1);
        }
    }

    // MultiPlayerGameMode.startDestroyBlock sends no slot, so where the item just selected broke the block at once, the
    // slot sent first in the next tick is all there is of it
    public void setCarriedItem(SetCarriedItem packet) {
        sentSlot = true;
        if (InventoryIndex.isHotbarSlot(packet.slot()) && (instantSlots & 1 << packet.slot()) != 0) {
            instantSlots = 0;
            progress.useSelected();
            dig.breakWithUnsentSlot();
        }
    }

    private void endUnsentSlot() {
        if (instantSlots != 0) {
            instantSlots = 0;
            breakOverTime();
        }
    }

    private void breakOverTime() {
        dig.interrupted().clear();
        endPrediction();
    }

    private boolean breaksByProgress() {
        return player.gameMode().isSurvival().isTrue() && !player.mayBeCreative();
    }

    // a dig that was resumed still has the sequence of the block broken at once in between
    private void endPrediction() {
        if (dig.startSeen()) {
            Predictions predictions = player.world().predictions();
            predictions.end(dig.startSequence(), GhostOutcome.CANCELLED);
            predictions.attack(dig.x(), dig.y(), dig.z(), dig.startSequence());
        }
    }

    private void finish(int x, int y, int z, long tick) {
        dig.actions().action();
        dig.unsent().target(x, y, z);
        dig.unsent().delay();
        if (dig.finishesInterrupted(x, y, z)) {
            dig.restoreInterrupted();
            progress.resumeInterrupted();
            resume(dig.interrupted().progress());
        } else if (!dig.isAt(x, y, z)) {
            dig.finishUnseen(tick);
            return;
        } else if (!dig.digging()) {
            resume(dig.unstarted().progress());
        }
        progress.updateBlock(dig);
        dig.interrupted().clear();
        finishing = true;
        finishSameItem = progress.sameItem();
    }

    // MultiPlayerGameMode.continueDestroyBlock starts nothing on the block it broke last, where the server sent it back
    private void resume(BreakProgress before) {
        boolean blockUnknown = dig.unstarted().blockUnknown();
        progress.blockAt(dig.startSequence(), dig.x(), dig.y(), dig.z());
        dig.resume(before);
        if (blockUnknown || !progress.blockKnown()) {
            dig.unknown(DigReason.BLOCK_NOT_CERTAIN);
        }
    }

    // MultiPlayerGameMode.stopDestroyBlock sends an abort only for a block still being broken, which is the one before
    // where the last start broke its block at once, or the same block with the item held before
    private void abort(int x, int y, int z, long tick) {
        if (dig.digging() && dig.startTick() == tick) {
            if (dig.isAt(x, y, z) && !dig.interrupted().isAt(x, y, z)) {
                endPrediction();
            } else {
                addProgress(tick);
            }
        }
        endUnsentSlot();
        if (dig.digging()) {
            player.tickOrder().emptySwings().abort();
        }
        if (dig.digging() && dig.isAt(x, y, z)) {
            dig.interrupted().interrupt(dig, tick);
            progress.interrupt();
        }
        abortTick = tick;
        dig.end(abortedByTeleport(tick) ? tick - 1 : tick);
    }

    // ClientPacketListener.handleMovePlayer aborts ahead of the tick, which goes on with the block from nothing
    private boolean abortedByTeleport(long tick) {
        return teleportAborts && teleportTick == tick && dig.startTick() < tick;
    }

    public void teleportAccepted() {
        teleportTick = player.ticks().count() + 1;
    }

    // MultiPlayerGameMode.attack sets destroyDelay with instabuild, which the break of a later tick counts down
    public void attack() {
        attacked = attackDelaysBreaks && player.mayBeCreative();
    }

    // LivingEntity.drop swings for what a click on a screen throws out, and no dig goes on under a screen
    public void containerClick(ContainerClick packet) {
        if (!attackKeyPunches && ScreenClick.mayThrow(packet)) {
            dig.actions().drop(TriState.UNKNOWN);
        }
    }

    private void drop() {
        progress.spendItem();
        if (!attackKeyPunches) {
            dig.actions().drop(player.inventory().selected().isEmpty());
        }
    }

    public void use(InteractionHand hand) {
        if (InteractionHand.MAIN_HAND.equals(hand)) {
            progress.spendItem();
        }
    }

    public void swing(Swing packet) {
        if (!attackKeyPunches && InteractionHand.MAIN_HAND.equals(packet.hand())) {
            dig.actions().swing();
        }
    }

    public void punch() {
        if (attackKeyPunches) {
            dig.actions().swing();
        }
    }

    public void tickEnd() {
        endUnsentSlot();
        long tick = player.ticks().count();
        dig.beforeTick();
        // Minecraft.continueAttack swings on every tick that adds progress
        if (dig.digging() && (dig.startTick() == tick || dig.actions().swungToBreak())) {
            addProgress(tick);
        }
        continueUnstarted(tick);
        if (finishing) {
            dig.finish(tick, finishSameItem);
            finishing = false;
        }
        dig.tickEnd(tick);
        if (attacked) {
            dig.delay();
            attacked = false;
        }
    }

    public void entitiesTicked() {
        progress.tickEnd();
    }

    private void continueUnstarted(long tick) {
        boolean interrupted = dig.continuesInterrupted();
        if (!dig.mayContinueUnstarted(tick) || sameItemAsBefore(interrupted).isFalse()) {
            dig.unstarted().noSwing();
            return;
        }
        DigPosition at = interrupted ? dig.interrupted().position() : dig.position();
        progress.blockAt(dig.startSequence(), at.x(), at.y(), at.z());
        float ofThisTick = interrupted ? progress.ofThisTickInterrupted() : progress.ofThisTick();
        dig.unstarted().swing(dig.startSequence(), at, ofThisTick, !progress.blockKnown());
    }

    private TriState sameItemAsBefore(boolean interrupted) {
        return interrupted ? progress.sameItemAsInterrupted() : progress.sameItem();
    }

    public void newPlayer(AfterContext context) {
        if (!context.cancelled()) {
            player.queueToPostPing(this::endWithPlayer);
        }
    }

    private void endWithPlayer() {
        dig.end(player.ticks().count() + 1);
        finishing = false;
    }
}
