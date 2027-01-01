/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.protocol.event.recording.RecordedPacket;
import ac.rook.protocol.event.recording.UnreadablePacket;
import ac.rook.protocol.packet.configuration.Configuration;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

// leaves private data and what nobody needs out of a recording. The packets of the chat go with their signatures, and a
// ChatLine has the text. One for each connection
public final class Redaction {

    public enum Copied {
        WHOLE,
        PARTLY,
        NOTHING
    }

    private static final Set<PacketType<?>> CHAT = Set.of(
            Play.Serverbound.CHAT,
            Play.Clientbound.PLAYER_CHAT,
            Play.Clientbound.SYSTEM_CHAT,
            Play.Clientbound.DISGUISED_CHAT,
            Play.Clientbound.DELETE_CHAT);
    private static final Set<PacketType<?>> DIALOG =
            Set.of(Play.Serverbound.CUSTOM_CLICK_ACTION, Configuration.Serverbound.CUSTOM_CLICK_ACTION);
    private static final PacketChange LEAVES_OUT = (_, _) -> true;

    // one table for every player, so it stays in the processor's cache
    private static final Map<PacketType<?>, PacketChange> CHANGES = changes();

    private final ProxyRedaction proxy = new ProxyRedaction();

    private static Map<PacketType<?>, PacketChange> changes() {
        Map<PacketType<?>, PacketChange> changes = new HashMap<>();
        CHAT.forEach(type -> changes.put(type, LEAVES_OUT));
        DIALOG.forEach(type -> changes.put(type, LEAVES_OUT));
        ProxyRedaction.collect(changes);
        PayloadRedaction.collect(changes);
        CommandRedaction.collect(changes);
        BookRedaction.collect(changes);
        return changes;
    }

    public static boolean isChat(PacketType<?> type) {
        return CHAT.contains(type);
    }

    public Copied apply(RecordedPacket packet, PacketType<?> type) {
        PacketChange change = CHANGES.get(type);
        if (change == null) {
            return Copied.WHOLE;
        }
        if (change == LEAVES_OUT) {
            return Copied.NOTHING;
        }
        try {
            if (!change.applyTo(proxy, packet)) {
                return Copied.WHOLE;
            }
            packet.length(); // encodes the change
            return Copied.PARTLY;
        } catch (RuntimeException unreadable) {
            return Copied.NOTHING;
        }
    }

    // one that cannot be read cannot be changed either, so nothing of it stays
    public boolean leavesOutUnreadable(UnreadablePacket packet) {
        return packet.type() != null && CHANGES.containsKey(packet.type());
    }
}
