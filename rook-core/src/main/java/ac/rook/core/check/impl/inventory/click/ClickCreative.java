/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.click;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.packet.type.PacketTypes;

public final class ClickCreative implements PacketCheck<SetCreativeModeSlot> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Click", "Creative", "Took a creative item outside creative mode")
            .alertAt(3, 10)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    @Override
    public PacketTypes<SetCreativeModeSlot> packetTypes() {
        return PacketTypes.of(Play.Serverbound.SET_CREATIVE_MODE_SLOT);
    }

    @Override
    public void packet(RookPlayer player, SetCreativeModeSlot click) {
        if (!player.mayBeCreative()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, "slot " + click.slot());
        }
    }
}
