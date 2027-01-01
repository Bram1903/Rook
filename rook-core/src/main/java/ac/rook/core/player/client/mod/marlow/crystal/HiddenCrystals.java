/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.marlow.crystal;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.action.aim.pick.IgnoredEntities;
import ac.rook.core.state.TriState;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public final class HiddenCrystals {

    private static final int MAX_CRYSTALS = 256;

    private final List<HiddenCrystal> hits = new ArrayList<>();

    @Getter(AccessLevel.PACKAGE)
    private boolean started;

    public void start() {
        started = true;
    }

    public void stop() {
        started = false;
        hits.clear();
    }

    public TriState hides(int entityId, long tick) {
        return hides(hits, entityId, tick);
    }

    IgnoredEntities at(long tick) {
        return hits.isEmpty() ? IgnoredEntities.NONE : new Hidden(List.copyOf(hits), tick);
    }

    // a hit on a hidden crystal does not hide it for longer
    void hit(int entityId, long tick, int sequence, boolean certain) {
        hits.removeIf(hit -> hit.endedBy(tick));
        if (hits.size() < MAX_CRYSTALS && !hides(entityId, tick).isTrue()) {
            hits.add(new HiddenCrystal(entityId, tick, sequence, certain));
        }
    }

    void mayAcknowledge(int sequence) {
        for (HiddenCrystal hit : hits) {
            if (hit.shownBy(sequence)) {
                hit.mayBeShown();
            }
        }
    }

    void acknowledged(int sequence) {
        hits.removeIf(hit -> hit.shownBy(sequence));
    }

    void newLevel() {
        hits.clear();
    }

    private static TriState hides(List<HiddenCrystal> hits, int entityId, long tick) {
        TriState hides = TriState.FALSE;
        for (HiddenCrystal hit : hits) {
            if (hit.hides(entityId, tick)) {
                if (hit.certain()) {
                    return TriState.TRUE;
                }
                hides = TriState.UNKNOWN;
            }
        }
        return hides;
    }

    private record Hidden(List<HiddenCrystal> hits, long tick) implements IgnoredEntities {

        @Override
        public boolean ignores(TrackedEntity entity) {
            return hides(hits, entity.id(), tick).canBeTrue();
        }
    }
}
