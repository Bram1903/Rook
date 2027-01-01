/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.hit;

import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.action.aim.hit.TickHits;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class EntityHits extends TickHits<EntityHit> {

    private int sentSoFar;

    @Getter
    private int sent;

    @Getter
    private @Nullable EntityHit newest;

    public EntityHits() {
        super(EntityHit::new);
    }

    public EntityHit take(int targetId, long tick) {
        sentSoFar++;
        newest = next().start(targetId, tick);
        return newest;
    }

    public void cancelled() {
        sentSoFar++;
        newest = null;
    }

    public void clearNewest() {
        newest = null;
    }

    @Nullable
    public EntityHit find(int targetId) {
        for (int index = 0; index < addedCount(); index++) {
            if (added(index).targetId() == targetId) {
                return added(index);
            }
        }
        return null;
    }

    public @Nullable CancelReason cancelledBy(int targetId) {
        for (int index = 0; index < addedCount(); index++) {
            CancelReason reason =
                    added(index).targetId() == targetId ? added(index).cancelledBy() : null;
            if (reason != null) {
                return reason;
            }
        }
        return null;
    }

    @Override
    public void tickEnd(long tick) {
        super.tickEnd(tick);
        sent = sentSoFar;
        sentSoFar = 0;
        newest = null;
    }
}
