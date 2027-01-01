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
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.type.PacketTypes;

public final class InteractBorder implements PacketCheck<Interact> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Interact", "Border", "Interacted with an entity outside the world border")
            .alertAt(3, 10)
            .banAt(20)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<Interact> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT);
    }

    @Override
    public void packet(RookPlayer player, Interact interact) {
        if (Interact.Action.ATTACK.equals(interact.action())) {
            return;
        }
        TrackedEntity target = player.entities().entity(interact.entityId());
        if (target == null || !target.present().isTrue()) {
            return;
        }
        PossiblePosition at = target.clientPosition(player.ticks().count() + 1);
        if (player.world().border().certainlyOutside(at.minX(), at.minZ(), at.maxX(), at.maxZ())) {
            flagAndMitigate(
                    player,
                    MitigationLadder.INTERACT,
                    target.type().identifier().path());
        }
    }
}
