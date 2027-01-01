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
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.mode.GameMode;

// Minecraft.startAttack stabs with every piercing weapon, and with nothing else
public final class AttackStab implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.COMBAT, "Attack", "Stab", "Stabbed without a spear or hit with one")
            .alertAt(1, 5)
            .banAt(10);

    private boolean stabbed;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(PacketGroups.ACTIONS, Play.Serverbound.PUNCH);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        ActionType action = ActionType.of(packet);
        if (action == ActionType.STAB) {
            stabbed = true;
            if (player.inventory().selectedPierces().isFalse()) {
                flagAndMitigate(player, MitigationLadder.HIT, "stabbed without a spear");
            }
        } else if (action == ActionType.ATTACK && mustStab(player)) {
            flagAndMitigate(player, MitigationLadder.HIT, "hit with a spear");
        } else if (stabbed
                && packet instanceof Punch
                && player.user().protocol().isAtLeast(Release.V26_3)) {
            flagAndMitigate(player, MitigationLadder.HIT, "swung after a stab");
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        stabbed = false;
    }

    private static boolean mustStab(RookPlayer player) {
        return player.user().protocol().isAtLeast(Release.V1_21_11)
                && player.gameMode().is(GameMode.SPECTATOR).isFalse()
                && player.inventory().selectedPierces().isTrue();
    }
}
