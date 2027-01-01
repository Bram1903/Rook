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
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.BundleItemSelected;
import ac.rook.protocol.packet.type.PacketTypes;

public final class MenuBundle implements PacketCheck<BundleItemSelected> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Menu", "Bundle", "Selected a bundle slot that does not exist")
            .alertAt(3, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    private static final int NONE = -1;
    private static final int MAX_SHOWN = 12; // BundleContents.getNumberOfItemsToShow

    @Override
    public PacketTypes<BundleItemSelected> packetTypes() {
        return PacketTypes.of(Play.Serverbound.BUNDLE_ITEM_SELECTED);
    }

    @Override
    public void packet(RookPlayer player, BundleItemSelected selected) {
        if (selected.selectedItemIndex() < NONE || selected.selectedItemIndex() >= MAX_SHOWN) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, "slot " + selected.selectedItemIndex());
        }
    }
}
