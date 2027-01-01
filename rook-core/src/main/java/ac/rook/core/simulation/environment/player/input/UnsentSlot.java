/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.input;

import ac.rook.core.player.replica.inventory.selection.SelectedSlot;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;

// Minecraft.handleKeybinds selects a slot after MultiPlayerGameMode.tick, which sends it only in the next tick. The use
// it ends no longer slows the player in between. A scroll back within the tick leaves nothing to send, and the server
// goes on with a use that slowed the player before
public final class UnsentSlot {

    private final UsingItem usingItem;
    private final SelectedSlot selectedSlot;
    private boolean mayStop;
    private boolean mayBeUnsent;
    private boolean stopped;

    public UnsentSlot(UsingItem usingItem, SelectedSlot selectedSlot) {
        this.usingItem = usingItem;
        this.selectedSlot = selectedSlot;
    }

    public void applyTo(Tick tick) {
        usingItem.mayHaveReleased(false);
        boolean using = tick.usingItem().isTrue();
        boolean sameUse = using && !usingItem.startedThisTick();
        boolean ended = stopped && sameUse && !selectedSlot.sentThisTick();
        if (ended) {
            usingItem.endUnsent();
            tick.usingItem(usingItem.using());
        }
        mayStop =
                tick.usingItem().canBeTrue() && !tick.mover().vehicle() && !usingItem.mayUse(InteractionHand.OFF_HAND);
        // the use starts behind the slot keys of its tick, so it slows the player in that one
        mayBeUnsent = sameUse && !ended && mayStop;
        if (mayBeUnsent) {
            tick.usingItem(TriState.UNKNOWN);
        }
    }

    public void simulated(SimulationResult result) {
        stopped = mayBeUnsent && result.everyFit(branch -> !branch.usingItem());
        // an item slows nobody down who rides
        boolean slows =
                !usingItem.slowedOnServer() || result.tick().itemUseSpeed().max() < 1.0;
        boolean usedOnServerOnly = usingItem.usedOnServer()
                && !usingItem.endedByServer()
                && !result.mover().vehicle()
                && result.everyFit(branch -> !slows || !branch.usingItem());
        usingItem.usedOnServerOnly(usedOnServerOnly);
        usingItem.usedOnServer(usingItem.usedOnServer() && !usedOnServerOnly);
        usingItem.mayHaveReleased(stopped || mayStop && !result.everyFit(Branch::usingItem));
    }
}
