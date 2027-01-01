/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.roar;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.release.Release;

public final class RavagerTracker {

    // Ravager.aiStep counts stunnedTick down from 40, then roarTick from 20 to 10
    private static final int TICKS_BEFORE_ROAR = 50;

    private final RookPlayer player;
    private final StunnedRavagers stunned;
    private final boolean roarsByItself;

    public RavagerTracker(RookPlayer player) {
        this.player = player;
        this.stunned = player.stunnedRavagers();
        this.roarsByItself = player.user().protocol().isBefore(Release.V1_21_6); // Ravager.roar
    }

    public void entityEvent(EntityEvent packet, AfterContext context) {
        if (!roarsByItself || !EntityEvent.Type.RAVAGER_STUNNED.equals(packet.event())) {
            return;
        }
        TrackedEntity ravager = player.entities().entity(packet.entityId(), context);
        if (ravager != null) {
            player.queueToPrePing(
                    () -> stunned.add(new StunnedRavager(ravager, player.ticks().count() + TICKS_BEFORE_ROAR)));
            player.queueToPostPing(() -> player.queueToTickEnd(TICKS_BEFORE_ROAR, stunned::removeOldest));
        }
    }
}
