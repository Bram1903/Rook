/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.action;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.play.serverbound.player.PlayerInput;
import ac.rook.protocol.packet.play.serverbound.player.ServerboundPlayerAbilities;
import ac.rook.protocol.packet.type.PacketTypes;

public final class Loaded implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Loaded", "Moved or interacted before the world loaded")
            .alertAt(3, 10)
            .banAt(10);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.MOVE_PLAYER,
                Play.Serverbound.PLAYER_INPUT,
                Play.Serverbound.PLAYER_ABILITIES,
                Play.Serverbound.ATTACK,
                Play.Serverbound.INTERACT,
                Play.Serverbound.USE_ITEM,
                Play.Serverbound.USE_ITEM_ON,
                Play.Serverbound.PUNCH);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (needsWorld(player, packet) && player.clientLoad().loaded().isFalse()) {
            flagAndMitigate(player, ladder(packet), packet.type().identifier().path());
        }
    }

    // ServerGamePacketListenerImpl drops the other ones itself until the client has loaded
    private static MitigationLadder ladder(ServerboundPacket packet) {
        boolean readBefore = packet instanceof PlayerInput || packet instanceof ServerboundPlayerAbilities;
        return readBefore ? MitigationLadder.PACKET : MitigationLadder.of(packet);
    }

    private static boolean needsWorld(RookPlayer player, ServerboundPacket packet) {
        return switch (packet) {
            case MovePlayer _ -> player.positions().moveFromTick().isTrue();
            case PlayerInput _, ServerboundPlayerAbilities _ -> true;
            case Attack _, Interact _, UseItem _, UseItemOn _, Punch _ ->
                !player.clientLoad().screenClosed();
            default -> false;
        };
    }
}
