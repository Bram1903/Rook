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
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

public final class InventoryInteract implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Interact", "Interacted with an inventory open")
            .alertAt(3, 10)
            .banAt(15)
            .withFamily();

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT, Play.Serverbound.PLAYER_COMMAND);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (!player.inventory().menus().open().isTrue()) {
            return;
        }
        String interaction = interaction(packet);
        if (interaction != null) {
            int level = flag(player, interaction);
            MitigationLadder.INVENTORY.climb(player, level);
            if (packet instanceof Interact) {
                MitigationLadder.INTERACT.climb(player, level);
            }
        }
    }

    private static @Nullable String interaction(ServerboundPacket packet) {
        return switch (packet) {
            case Interact interact
            when !Interact.Action.ATTACK.equals(interact.action()) -> "interacted with entity " + interact.entityId();
            case PlayerCommand command
            when PlayerCommand.Action.OPEN_INVENTORY.equals(command.action()) -> "opened the mount inventory";
            default -> null;
        };
    }
}
