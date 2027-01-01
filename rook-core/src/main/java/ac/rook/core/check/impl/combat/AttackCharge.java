/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.combat;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.mode.GameMode;

public final class AttackCharge implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.COMBAT, "Attack", "Charge", "Attacked before the weapon was charged")
            .alertAt(3, 10)
            .banAt(10);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.ACTIONS;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (!ActionType.of(packet).attacks()
                || player.user().protocol().isBefore(Release.V1_21_11)
                || player.gameMode().is(GameMode.SPECTATOR).canBeTrue()) {
            return;
        }
        if (!player.attackStrength().chargedEnough()) {
            flagAndMitigate(player, MitigationLadder.HIT);
        } else if (!player.attackStrength().chargedAsSent()) {
            player.mitigations().mitigate(Mitigation.ATTACK_CANCELLED);
        }
    }
}
