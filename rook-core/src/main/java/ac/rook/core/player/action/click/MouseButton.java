/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;

final class MouseButton {

    private final RookPlayer player;
    private final String name;
    private final ClickPool pool = new ClickPool();
    private final ClickRate rate = new ClickRate();
    private boolean overLimit;
    private boolean cancelling;

    MouseButton(RookPlayer player, String name) {
        this.player = player;
        this.name = name;
    }

    void clicked(int count) {
        rate.add(count);
    }

    int perSecond() {
        return rate.perSecond();
    }

    boolean cancels(ButtonLimit limit, MitigationType type, long nanos) {
        if (pool.take(limit)) {
            return false;
        }
        if (!overLimit) {
            overLimit = true;
            ReachedLimit reached = new ReachedLimit(Limit.CLICKS, rate.perSecond(), limit.perSecond(), name);
            String detail = name + ", " + limit.describe();
            cancelling = player.limits().apply(reached, LimitAction.of(type), detail, nanos);
        }
        return cancelling;
    }

    void tickEnd(ButtonLimit limit, long tickNanos) {
        pool.tickEnd(limit, tickNanos);
        rate.tickEnd();
        overLimit = false;
        cancelling = false;
    }
}
