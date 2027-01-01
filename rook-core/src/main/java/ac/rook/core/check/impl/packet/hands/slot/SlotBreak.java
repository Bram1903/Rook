/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.slot;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.core.player.client.tick.order.OrderViolation;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.type.PacketTypes;

// Minecraft.handleKeybinds goes on with no break behind a start that broke its block, and startDestroyBlock sends no
// selected slot, so one follows only for a use or an attack
public final class SlotBreak implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Slot", "Break", "Broke a block before switching slot")
            .alertAt(1, 5)
            .banAt(10);

    private boolean started;
    private boolean switched;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(PacketGroups.ACTIONS, Play.Serverbound.SET_CARRIED_ITEM);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (player.tickOrder().broke(OrderViolation.SLOT_BREAK)) {
            flagAndMitigate(player, MitigationLadder.BREAK, MitigationLadder.SLOT, "");
        }
        ActionType action = ActionType.of(packet);
        if (action == ActionType.START_BREAK) {
            started = true;
            switched = false;
        } else if (packet instanceof SetCarriedItem) {
            switched = started;
        } else if (action != ActionType.NONE) {
            switched = false;
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        if (switched && player.dig().brokeInstantly()) {
            flagAndMitigate(player, MitigationLadder.BREAK, MitigationLadder.SLOT, "after instantly breaking a block");
        }
        started = false;
        switched = false;
    }
}
