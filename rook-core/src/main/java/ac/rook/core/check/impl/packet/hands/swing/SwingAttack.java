/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.swing;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.UnsentSwing;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.mode.GameMode;

public final class SwingAttack implements PacketCheck<ServerboundPacket>, PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Swing", "Attack", "Attacked without swinging")
            .alertAt(1, 5)
            .banAt(5)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private boolean swingDue;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.GAME_THREAD;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (swingDue && !swingsMainHand(packet)) {
            flagAndMitigate(
                    player,
                    MitigationLadder.ATTACK,
                    packet.type().identifier().path() + " instead of a swing after attacking");
        }
        swingDue = (attacks(packet) && !UnsentSwing.possible(player) || stabs(player, packet))
                && player.gameMode().is(GameMode.SPECTATOR).isFalse();
    }

    @Override
    public void pong(RookPlayer player, Pong packet) {
        packet(player, packet);
    }

    private static boolean swingsMainHand(ServerboundPacket packet) {
        return packet instanceof Punch
                || packet instanceof Swing swing && InteractionHand.MAIN_HAND.equals(swing.hand());
    }

    private static boolean attacks(ServerboundPacket packet) {
        return packet instanceof Attack
                || packet instanceof Interact interact && Interact.Action.ATTACK.equals(interact.action());
    }

    // from 26.3 a stab sends no punch
    private static boolean stabs(RookPlayer player, ServerboundPacket packet) {
        return ActionType.of(packet) == ActionType.STAB
                && !player.user().protocol().isAtLeast(Release.V26_3);
    }
}
