/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.protocol.geometry.direction.Direction;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// whether the last start or change of side was one the client sends only for another block or side
@Getter
public final class RepeatedDig {

    private boolean start;
    private boolean change;

    @Getter(AccessLevel.NONE)
    private @Nullable Direction face;

    // MultiPlayerGameMode.startDestroyBlock sends nothing for the block it already breaks with the same item
    void compareStart(Dig dig, int x, int y, int z, Direction side, boolean sameItem) {
        start = dig.runs() && dig.unknown() == null && dig.isAt(x, y, z) && sameItem;
        change = false;
        face = side;
    }

    // MultiPlayerGameMode.continueDestroyBlock sends another side of the block it breaks, once its delay is over
    void compareChange(Dig dig, int x, int y, int z, Direction side, long tick) {
        boolean known = dig.runs() && !dig.interrupted().present();
        boolean sameSide = side.equals(face);
        start = false;
        change = known && (!dig.isAt(x, y, z) || sameSide || dig.startTick() == tick) || dig.inDelay(tick);
        face = side;
    }
}
