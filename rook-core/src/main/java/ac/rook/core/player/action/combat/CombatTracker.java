/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.combat;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.event.DamageEvent;

public final class CombatTracker {

    private final RookPlayer player;
    private final Combat combat;

    public CombatTracker(RookPlayer player) {
        this.player = player;
        this.combat = player.combat();
    }

    public void attack(int targetId, long nanos) {
        TrackedEntity target = player.entities().entity(targetId);
        if (target != null && target.attackable()) {
            combat.hit(nanos);
            combat.lastAttack(nanos);
            combat.target(targetId);
        }
    }

    // the cause of an arrow is who shot it. A fall, a fire and the player's own explosion have none beside the player
    public void damageEvent(DamageEvent packet, AfterContext context) {
        Integer attacker = packet.sourceCauseId();
        if (player.isOwn(packet.entityId(), context) && attacker != null && attacker != packet.entityId()) {
            combat.hit(context.nanos());
        }
    }

    public void newPlayer(AfterContext context) {
        if (!context.cancelled()) {
            combat.end();
        }
    }
}
