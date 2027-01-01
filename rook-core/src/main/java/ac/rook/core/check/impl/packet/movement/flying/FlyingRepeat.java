/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.flying;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.ServerboundPlayerAbilities;
import ac.rook.protocol.packet.type.PacketTypes;

public final class FlyingRepeat implements PacketCheck<ServerboundPlayerAbilities> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Flying", "Repeat", "Sent the same flying state twice")
            .alertAt(5, 10)
            .banAt(20);

    @Override
    public PacketTypes<ServerboundPlayerAbilities> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ABILITIES);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPlayerAbilities abilities) {
        if (player.abilities().flyingRepeated().isTrue()) {
            flagAndMitigate(player, MitigationLadder.PACKET, abilities.flying() ? "flying" : "not flying");
        }
    }
}
