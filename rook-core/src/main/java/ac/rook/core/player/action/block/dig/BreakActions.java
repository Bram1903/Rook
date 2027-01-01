/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.state.TriState;

public final class BreakActions {

    private int swings;
    private int drops;
    private int actions;
    private boolean lastActionSwung;
    private int swingsSoFar;
    private int dropsSoFar;
    private int swungDrops;
    private int actionsSoFar;
    private boolean swungSoFar;

    public boolean unswung() {
        return actions > swings || actions > 0 && !lastActionSwung;
    }

    public int breakingSwings() {
        return Math.max(0, swings - drops);
    }

    public boolean swungToBreak() {
        return swingsSoFar > swungDrops;
    }

    boolean swungOnce() {
        return swingsSoFar == 1;
    }

    boolean certainlySwung() {
        return swingsSoFar > dropsSoFar;
    }

    public void action() {
        actionsSoFar++;
        swungSoFar = false;
    }

    public void swing() {
        swingsSoFar++;
        swungSoFar = true;
    }

    // LocalPlayer.drop, which Minecraft.handleKeybinds swings for only with something in the hand
    public void drop(TriState emptyHand) {
        dropsSoFar += emptyHand.canBeFalse() ? 1 : 0;
        swungDrops += emptyHand.isFalse() ? 1 : 0;
    }

    public void tickEnd() {
        swings = swingsSoFar;
        drops = dropsSoFar;
        actions = actionsSoFar;
        lastActionSwung = swungSoFar;
        swingsSoFar = 0;
        dropsSoFar = 0;
        swungDrops = 0;
        actionsSoFar = 0;
    }
}
