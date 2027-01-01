/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.client;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.network.client.ChatVisibility;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.chat.ServerboundChat;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;

public final class SettingsChat implements PacketCheck<ServerboundPacket> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Settings", "Chat", "Sent a chat message with chat hidden")
            .alertAt(3, 10)
            .banAt(10);

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CHAT, Play.Serverbound.CHAT_COMMAND_SIGNED);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (player.settings().chatIs(ChatVisibility.HIDDEN)) {
            flag(player, "chat is hidden");
        } else if (packet instanceof ServerboundChat
                && player.user().protocol().isAtLeast(Release.V26_1)
                && player.settings().chatIs(ChatVisibility.SYSTEM)) {
            flag(player, "chat is set to commands only");
        }
    }
}
