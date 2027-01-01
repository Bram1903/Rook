/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

// what a swing at a block is where no start came with it: MultiPlayerGameMode.continueDestroyBlock counts down
// destroyDelay, or goes on with the last block it was on
public final class UnsentBreak {

    private final DigPosition target = new DigPosition();

    private int delay;
    private boolean targetKnown = true;
    private boolean targeted;

    public int swingsOverDelay(int swings) {
        int counted = Math.min(delay, swings);
        delay -= counted;
        return swings - counted;
    }

    // MultiPlayerGameMode.sameDestroyTarget, which compares the item too. A slot the player scrolled past in between is
    // never sent, so it may have started with any
    public boolean mayBeOn(int atX, int atY, int atZ) {
        return !targetKnown || targeted && target.isAt(atX, atY, atZ);
    }

    void endDelay() {
        delay = 0;
    }

    boolean mayBeInDelay() {
        return delay > 0;
    }

    public void delay() {
        delay = Dig.DESTROY_DELAY;
    }

    public void target(int atX, int atY, int atZ) {
        target.set(atX, atY, atZ);
        targeted = true;
        targetKnown = true;
    }

    public void targetUnknown() {
        targetKnown = false;
    }
}
