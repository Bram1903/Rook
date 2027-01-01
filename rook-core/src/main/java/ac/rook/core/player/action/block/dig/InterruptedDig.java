/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.player.action.block.dig.progress.BreakProgress;
import lombok.Getter;

// MultiPlayerGameMode.startDestroyBlock leaves the break it aborts in place where the new block breaks at once
@Getter
public final class InterruptedDig {

    private final DigPosition position = new DigPosition();
    private final BreakProgress progress = new BreakProgress();
    private long tick = Dig.NEVER;

    public boolean present() {
        return tick != Dig.NEVER;
    }

    public boolean isAt(int atX, int atY, int atZ) {
        return present() && position.isAt(atX, atY, atZ);
    }

    public void interrupt(Dig dig, long tick) {
        position.set(dig.position());
        dig.copyProgress(progress);
        this.tick = tick;
    }

    // MultiPlayerGameMode.startDestroyBlock keeps the last block it was on where it breaks another at once
    void stop(Dig dig) {
        position.set(dig.position());
        progress.set(dig.unstarted().progress());
        tick = dig.changeTick();
    }

    void add(float tickProgress) {
        progress.add(tickProgress, false);
    }

    public void clear() {
        tick = Dig.NEVER;
    }
}
