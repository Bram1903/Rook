/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.hit;

import ac.rook.core.state.SplitState;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class EntityReach {

    private double range;
    private double rangeAtRest;
    private double picked; // by an item whose range the attack may ignore, as far as its look goes at rest
    private double serverRange; // with the attribute the server sent last
    private long rangePing;
    private double margin;
    private double min;
    private boolean pickMayUseItem;
    private boolean marginCertain;
    private boolean motionUnknown;

    public void clear() {
        range = 0.0;
        rangeAtRest = 0.0;
        picked = 0.0;
        serverRange = 0.0;
        rangePing = SplitState.CONFIRMED;
        margin = 0.0;
        min = 0.0;
        pickMayUseItem = false;
        marginCertain = true;
        motionUnknown = false;
    }
}
