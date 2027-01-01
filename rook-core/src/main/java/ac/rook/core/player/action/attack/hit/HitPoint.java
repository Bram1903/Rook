/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.hit;

import ac.rook.core.entity.interpolation.flight.CulledPath;
import ac.rook.core.player.action.aim.hit.ClickedPoint;
import ac.rook.core.player.action.aim.pick.Pick;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class HitPoint {

    private final ClickedPoint sent = new ClickedPoint();
    private final ClickedPoint beforeMargin = new ClickedPoint();

    @Setter
    private boolean marginKnown;

    void clear() {
        sent.clear();
        beforeMargin.clear();
        marginKnown = false;
    }

    void move(CulledPath path, int culled, int to) {
        sent.move(path, culled, to);
        beforeMargin.move(path, culled, to);
    }

    public void cast(Pick pick, int aim) {
        sent.cast(pick, aim);
        beforeMargin.cast(pick, aim);
    }

    boolean offLook(boolean pickMayUseItem) {
        boolean known = !pickMayUseItem || marginKnown;
        return known && sent.offLook() && !beforeMargin.onLook();
    }
}
