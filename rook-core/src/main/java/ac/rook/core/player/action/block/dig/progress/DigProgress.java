/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class DigProgress {

    private final RookPlayer player;
    private final DigTool tool = new DigTool();
    private final DigTool interruptedTool = new DigTool();
    private final DigTool unsentTool = new DigTool();
    private final List<BlockState> states = new ArrayList<>();
    private final PreviousFeet feet = new PreviousFeet();
    private final DestroyProgress destroyProgress;
    private final EyeInWater eyeInWater;
    private boolean blockCertain;

    public DigProgress(RookPlayer player) {
        this.player = player;
        this.destroyProgress = new DestroyProgress(player);
        this.eyeInWater = new EyeInWater(player.world(), player.eye());
    }

    public void start(Dig dig) {
        tool.start(player.inventory().selected());
        states.clear();
        updateBlock(dig);
    }

    // MultiPlayerGameMode.startDestroyBlock keeps destroyingItem where it breaks a block at once
    public void interrupt() {
        interruptedTool.copy(tool);
    }

    public void resumeInterrupted() {
        tool.copy(interruptedTool);
    }

    public boolean blockKnown() {
        return !states.isEmpty();
    }

    public void addSelected() {
        tool.add(player.inventory().selected());
    }

    public int instantSlots() {
        int slots = 0;
        for (int slot = 0; slot < InventoryIndex.HOTBAR_SIZE; slot++) {
            unsentTool.start(player.inventory().menu().hotbar(slot));
            if (progressWith(unsentTool) >= 1.0F) {
                slots |= 1 << slot;
            }
        }
        return slots;
    }

    public void useSelected() {
        tool.start(player.inventory().selected());
    }

    public void spendItem() {
        tool.spend();
        interruptedTool.spend();
    }

    public void updateBlock(Dig dig) {
        update(dig.startSequence(), dig.x(), dig.y(), dig.z());
    }

    public void blockAt(int startSequence, int x, int y, int z) {
        states.clear();
        update(startSequence, x, y, z);
        states.removeIf(BlockState::isAir);
    }

    private void update(int startSequence, int x, int y, int z) {
        PossibleBlock block = player.world().blockWithoutPrediction(startSequence, x, y, z);
        blockCertain = !(block instanceof PossibleBlock.Unknown);
        switch (block) {
            case PossibleBlock.Certain(BlockState state) -> add(state);
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                add(first);
                add(second);
            }
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> addAll(oneOf);
        }
        if (states.size() > 1) {
            states.removeIf(BlockState::isAir); // MultiPlayerGameMode.continueDestroyBlock ends a dig on air
        }
    }

    public TriState sameItem() {
        return tool.sameItemAs(player.inventory().selected());
    }

    public TriState sameItemAsInterrupted() {
        return interruptedTool.sameItemAs(player.inventory().selected());
    }

    public boolean mayHoldDebugStick() {
        return player.inventory().selected().isHolding(ItemType.DEBUG_STICK).canBeTrue();
    }

    public float ofThisTick() {
        return ofThisTick(tool);
    }

    public float ofThisTickInterrupted() {
        return ofThisTick(interruptedTool);
    }

    private float ofThisTick(DigTool tool) {
        tool.updateSpent(player.inventory().selected());
        return progressWith(tool);
    }

    private float progressWith(DigTool tool) {
        return destroyProgress.maxProgress(tool.stacks(), states, onGround() || movedUnseen(), inWater());
    }

    public boolean breaksInstantly() {
        return blockCertain
                && !movedUnseen()
                && destroyProgress.breaksInstantly(player.inventory().selected(), states, onGround(), inWater());
    }

    public void tickEnd() {
        feet.tickEnd(player.positions(), player.vehicle(), player.ticks().count());
    }

    private boolean onGround() {
        return player.positions().previous().onGround();
    }

    private TriState inWater() {
        PossiblePosition possible = feet.possible();
        return possible == null || movedUnseen() ? TriState.UNKNOWN : eyeInWater.at(possible);
    }

    // LocalPlayer.sendPosition sends nothing with the camera on another entity
    private boolean movedUnseen() {
        return player.trackers().simulation().movedUnseen();
    }

    private void addAll(@Nullable List<BlockSummary> oneOf) {
        for (int index = 0; oneOf != null && index < oneOf.size(); index++) {
            add(oneOf.get(index).anyState());
        }
    }

    private void add(BlockState state) {
        if (!states.contains(state)) {
            states.add(state);
        }
    }
}
