/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.chat;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.type.ChatTypeBound;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.chat.DisguisedChat;
import ac.rook.protocol.packet.play.clientbound.chat.PlayerChat;
import ac.rook.protocol.packet.play.clientbound.chat.SystemChat;
import ac.rook.protocol.packet.type.PacketType;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

// reads the chat of one player from their packets. A command is not chat, as a password is one too
public final class ChatReader {

    private static final int MAX_CHARACTERS = 1024;
    private static final String TO = " → ";
    private static final Map<PacketType<?>, Function<RecordedPacket, Optional<ChatLine>>> SHOWN = Map.of(
            Play.Clientbound.PLAYER_CHAT,
            packet -> shown(packet.read(Play.Clientbound.PLAYER_CHAT)),
            Play.Clientbound.DISGUISED_CHAT,
            packet -> shown(packet.read(Play.Clientbound.DISGUISED_CHAT)),
            Play.Clientbound.SYSTEM_CHAT,
            packet -> shown(packet.read(Play.Clientbound.SYSTEM_CHAT)));

    private final String player;

    public ChatReader(String player) {
        this.player = player;
    }

    public Optional<ChatLine> read(RecordedPacket packet) {
        PacketType<?> type = packet.type();
        try {
            if (type.equals(Play.Serverbound.CHAT)) {
                String message = packet.read(Play.Serverbound.CHAT).message();
                return line(ChatLine.Kind.TYPED, player, message);
            }
            Function<RecordedPacket, Optional<ChatLine>> shown = SHOWN.get(type);
            boolean seen = shown != null && !packet.cancelled() && packet.origin() != Origin.ROOK;
            return seen ? shown.apply(packet) : Optional.empty();
        } catch (RuntimeException _) {
            return Optional.empty(); // unreadable, as the packet itself is then
        }
    }

    private static Optional<ChatLine> shown(PlayerChat chat) {
        Text unsigned = chat.unsignedContent();
        String content = chat.content();
        String message = unsigned != null ? unsigned.plain() : content != null ? content : "";
        return line(ChatLine.Kind.SHOWN, sender(chat.chatType()), message);
    }

    private static Optional<ChatLine> shown(DisguisedChat chat) {
        return line(ChatLine.Kind.SHOWN, sender(chat.chatType()), chat.message().plain());
    }

    // one the client translates is a notice of the server, such as a death, and one above the hotbar is no chat
    private static Optional<ChatLine> shown(SystemChat chat) {
        Text content = chat.content();
        if (chat.overlay() || content.translationKey() != null) {
            return Optional.empty();
        }
        return line(ChatLine.Kind.SHOWN, "", content.plain());
    }

    private static String sender(ChatTypeBound chatType) {
        String name = chatType.name().plain();
        Text target = chatType.targetName();
        return target == null ? name : name + TO + target.plain();
    }

    private static Optional<ChatLine> line(ChatLine.Kind kind, String sender, String message) {
        return message.isBlank()
                ? Optional.empty()
                : Optional.of(new ChatLine(kind, shortened(sender), shortened(message)));
    }

    private static String shortened(String text) {
        return text.length() <= MAX_CHARACTERS ? text : text.substring(0, MAX_CHARACTERS);
    }
}
