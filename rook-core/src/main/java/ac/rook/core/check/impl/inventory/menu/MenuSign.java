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
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ServerboundSignUpdate;
import ac.rook.protocol.packet.type.PacketTypes;

public final class MenuSign implements PacketCheck<ServerboundSignUpdate> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Menu", "Sign", "Edited a sign the server did not open")
            .alertAt(3, 10)
            .gradualMitigations()
            .lastingMitigationsAt(5)
            .withFamily();

    @Override
    public PacketTypes<ServerboundSignUpdate> packetTypes() {
        return PacketTypes.of(Play.Serverbound.SIGN_UPDATE);
    }

    @Override
    public void packet(RookPlayer player, ServerboundSignUpdate sign) {
        if (player.signEditors().wasOpen().isFalse()) {
            String details = sign.x() + " " + sign.y() + " " + sign.z();
            flagAndMitigate(player, MitigationLadder.INVENTORY, details);
        }
    }
}
