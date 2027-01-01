/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.target.entity;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PickTargets;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

public final class TargetEntity implements TickEndCheck, PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Target", "Entity", "Targeted two entities at once")
            .alertAt(1, 5)
            .banAt(3);

    private int entityId = PickTargets.NO_ENTITY;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.ATTACK, Play.Serverbound.INTERACT);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        int target = PickTargets.entityId(packet);
        if (entityId != PickTargets.NO_ENTITY
                && target != entityId
                && !player.pickRules()
                        .mayTargetBoth(target, entityId, player.ticks().count() + 1)) {
            flagAndMitigate(player, MitigationLadder.of(packet), "entity " + target + " after entity " + entityId);
        }
        entityId = target;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        entityId = PickTargets.NO_ENTITY;
    }
}
