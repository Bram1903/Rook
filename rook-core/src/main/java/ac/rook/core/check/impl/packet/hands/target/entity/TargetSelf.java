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
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PickTargets;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.mode.GameMode;

// ProjectileUtil.getEntityHitResult leaves out the camera's own entity
public final class TargetSelf implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(CheckCategory.PACKET, "Target", "Self", "Targeted themselves")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.ATTACK, Play.Serverbound.INTERACT);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        boolean ownCamera = player.gameMode().is(GameMode.SPECTATOR).isFalse();
        if (ownCamera && PickTargets.entityId(packet) == player.user().entityId()) {
            flagAndMitigate(player, MitigationLadder.of(packet));
        }
    }
}
