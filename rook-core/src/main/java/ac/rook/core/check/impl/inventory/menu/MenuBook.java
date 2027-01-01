/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.menu;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.EditBook;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;

// LocalPlayer.openItemGui opens the editor for a book used, and BookEditScreen closes as it sends
public final class MenuBook implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Menu", "Book", "Edited a book that was not open")
            .alertAt(3, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    private boolean mainHandUsed;
    private boolean offHandUsed;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.USE_ITEM, Play.Serverbound.EDIT_BOOK);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        switch (packet) {
            case UseItem use when InteractionHand.OFF_HAND.equals(use.hand()) -> offHandUsed = true;
            case UseItem _ -> mainHandUsed = true;
            case EditBook book -> edited(player, book.slot());
            default -> {}
        }
    }

    private void edited(RookPlayer player, int slot) {
        boolean offHand = slot == InventoryIndex.OFF_HAND;
        boolean used = offHand ? offHandUsed : mainHandUsed;
        boolean held =
                offHand || player.inventory().selectedSlot().state().is(slot).canBeTrue();
        if (!used || !held) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, "slot " + slot);
        }
        mainHandUsed = false;
        offHandUsed = false;
    }
}
