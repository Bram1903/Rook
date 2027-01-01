/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.interact;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.entity.PickableTypes;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.cast.SentPoint;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.type.PacketTypes;

import java.util.Locale;

public final class InteractPoint implements PacketCheck<Interact>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Interact", "Point", "Clicked outside the hitbox of an entity")
            .alertAt(5, 10)
            .banAt(50)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<Interact> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT);
    }

    @Override
    public void packet(RookPlayer player, Interact interact) {
        if (interact.position() == null) {
            return;
        }
        TrackedEntity target = player.entities().entity(interact.entityId());
        if (target == null || !target.present().isTrue() || !PickableTypes.exact(target.type())) {
            return;
        }
        if (InterpolatedTypes.attachedToBlock(target.type())) { // its position is inside its box, tickEnd has the point
            return;
        }
        double off = offBox(interact, target.dimensions())
                - PickableTypes.pickRadius(target.type(), player.user().data());
        if (off > SentPoint.rounding(interact)) {
            String details = String.format(
                    Locale.ROOT,
                    "%s, %.4f blocks outside the hitbox",
                    target.type().identifier().path(),
                    off);
            flagAndMitigate(player, MitigationLadder.INTERACT, details);
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        EntityHits hits = player.interactions();
        for (int index = 0; index < hits.count(); index++) {
            if (hits.get(index).pointOffLook()) {
                flagAndMitigate(player, MitigationLadder.INTERACT, "not where the player looked");
            }
        }
    }

    private static double offBox(Interact interact, TrackedDimensions size) {
        double horizontal = Math.max(Math.abs(interact.x()), Math.abs(interact.z())) - size.sideways();
        double vertical = Math.max(-size.below() - interact.y(), interact.y() - size.above());
        return Math.max(horizontal, vertical);
    }
}
