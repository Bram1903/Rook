/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.hands;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

public final class InventoryAttack implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Attack", "Attacked with an inventory open")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.ATTACK, Play.Serverbound.INTERACT, Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        boolean closed = player.inventory().menus().open().isFalse();
        if (!closed && !player.inventory().menus().open().isTrue()) {
            return;
        }
        String attack = attack(packet);
        if (attack != null) {
            flagAndMitigate(
                    player,
                    MitigationLadder.INVENTORY,
                    MitigationLadder.ATTACK,
                    closed ? attack + " after closing the inventory" : attack);
        }
    }

    private static @Nullable String attack(ServerboundPacket packet) {
        return switch (packet) {
            case Attack attack -> "hit entity " + attack.entityId();
            case Interact interact
            when Interact.Action.ATTACK.equals(interact.action()) -> "hit entity " + interact.entityId();
            case PlayerAction action when PlayerAction.Action.STAB.equals(action.action()) -> "stabbed";
            default -> null;
        };
    }
}
