/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.connection;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.common.serverbound.ServerboundKeepAlive;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

public final class KeepAliveLate implements PacketCheck<ServerboundKeepAlive> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Keep Alive", "Responded too late to a keep alive")
            .alertAt(5, 10)
            .banAt(50);

    @Override
    public PacketTypes<ServerboundKeepAlive> packetTypes() {
        return PacketTypes.of(Play.Serverbound.KEEP_ALIVE);
    }

    @Override
    public void packet(RookPlayer player, ServerboundKeepAlive packet) {
        if (player.keepAlives().lastLate()) {
            flag(player);
        }
    }
}
