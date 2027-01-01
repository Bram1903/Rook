/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.listener;

import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.PacketTypes;

import java.util.HashSet;
import java.util.Set;

// a type no list names is stopped
final class CancelledPackets {

    private static final PacketTypes<ClientboundPacket> CONNECTION = PacketTypes.of(
            Play.Clientbound.KEEP_ALIVE,
            Play.Clientbound.PING,
            Play.Clientbound.PONG_RESPONSE,
            Play.Clientbound.DISCONNECT,
            Play.Clientbound.TRANSFER,
            Play.Clientbound.START_CONFIGURATION,
            Play.Clientbound.CUSTOM_PAYLOAD,
            Play.Clientbound.COOKIE_REQUEST,
            Play.Clientbound.STORE_COOKIE,
            Play.Clientbound.RESOURCE_PACK_PUSH,
            Play.Clientbound.RESOURCE_PACK_POP,
            Play.Clientbound.SERVER_DATA,
            Play.Clientbound.SERVER_LINKS,
            Play.Clientbound.CUSTOM_REPORT_DETAILS,
            Play.Clientbound.LOW_DISK_SPACE_WARNING);

    private static final PacketTypes<ClientboundPacket> CHAT = PacketTypes.of(
            Play.Clientbound.SYSTEM_CHAT,
            Play.Clientbound.PLAYER_CHAT,
            Play.Clientbound.DISGUISED_CHAT,
            Play.Clientbound.DELETE_CHAT,
            Play.Clientbound.COMMANDS,
            Play.Clientbound.COMMAND_SUGGESTIONS,
            Play.Clientbound.CUSTOM_CHAT_COMPLETIONS,
            Play.Clientbound.SHOW_DIALOG,
            Play.Clientbound.CLEAR_DIALOG);

    private static final PacketTypes<ClientboundPacket> SCREEN = PacketTypes.of(
            Play.Clientbound.TAB_LIST,
            Play.Clientbound.PLAYER_INFO_UPDATE,
            Play.Clientbound.PLAYER_INFO_REMOVE,
            Play.Clientbound.SET_OBJECTIVE,
            Play.Clientbound.SET_DISPLAY_OBJECTIVE,
            Play.Clientbound.SET_SCORE,
            Play.Clientbound.RESET_SCORE,
            Play.Clientbound.SET_PLAYER_TEAM,
            Play.Clientbound.BOSS_EVENT,
            Play.Clientbound.SET_TITLE_TEXT,
            Play.Clientbound.SET_SUBTITLE_TEXT,
            Play.Clientbound.SET_ACTION_BAR_TEXT,
            Play.Clientbound.SET_TITLES_ANIMATION,
            Play.Clientbound.CLEAR_TITLES,
            Play.Clientbound.WAYPOINT);

    private static final PacketTypes<ClientboundPacket> PROGRESS = PacketTypes.of(
            Play.Clientbound.UPDATE_RECIPES,
            Play.Clientbound.RECIPE_BOOK_ADD,
            Play.Clientbound.RECIPE_BOOK_REMOVE,
            Play.Clientbound.RECIPE_BOOK_SETTINGS,
            Play.Clientbound.UPDATE_ADVANCEMENTS,
            Play.Clientbound.SELECT_ADVANCEMENTS_TAB,
            Play.Clientbound.AWARD_STATS,
            Play.Clientbound.UPDATE_TAGS,
            Play.Clientbound.MAP_ITEM_DATA,
            Play.Clientbound.CHANGE_DIFFICULTY);

    private static final PacketTypes<ClientboundPacket> PASSING_TO_CLIENT =
            PacketTypes.of(CONNECTION, CHAT, SCREEN, PROGRESS);

    private static final PacketTypes<ServerboundPacket> PASSING_TO_SERVER = PacketTypes.of(
            Play.Serverbound.KEEP_ALIVE,
            Play.Serverbound.PONG,
            Play.Serverbound.PING_REQUEST,
            Play.Serverbound.CONFIGURATION_ACKNOWLEDGED,
            Play.Serverbound.CLIENT_INFORMATION,
            Play.Serverbound.CUSTOM_PAYLOAD,
            Play.Serverbound.COOKIE_RESPONSE,
            Play.Serverbound.RESOURCE_PACK,
            Play.Serverbound.CHAT,
            Play.Serverbound.CHAT_ACK,
            Play.Serverbound.CHAT_SESSION_UPDATE,
            Play.Serverbound.CHAT_COMMAND,
            Play.Serverbound.CHAT_COMMAND_SIGNED,
            Play.Serverbound.COMMAND_SUGGESTION,
            Play.Serverbound.CUSTOM_CLICK_ACTION,
            Play.Serverbound.RECIPE_BOOK_CHANGE_SETTINGS,
            Play.Serverbound.RECIPE_BOOK_SEEN_RECIPE,
            Play.Serverbound.SEEN_ADVANCEMENTS);

    static final PacketTypes<ServerboundPacket> ACKNOWLEDGEMENTS =
            PacketTypes.of(Play.Serverbound.ACCEPT_TELEPORTATION, Play.Serverbound.CHUNK_BATCH_RECEIVED);

    static final PacketTypes<ClientboundPacket> TO_CLIENT = without(Play.Clientbound.types(), PASSING_TO_CLIENT);

    static final PacketTypes<ServerboundPacket> TO_SERVER =
            without(Play.Serverbound.types(), PacketTypes.of(PASSING_TO_SERVER, ACKNOWLEDGEMENTS));

    private CancelledPackets() {}

    private static <P extends Packet> PacketTypes<P> without(
            Iterable<? extends PacketType<? extends P>> all, PacketTypes<P> passing) {
        Set<PacketType<? extends P>> stopped = new HashSet<>();
        for (PacketType<? extends P> type : all) {
            if (!passing.contains(type)) {
                stopped.add(type);
            }
        }
        return PacketTypes.of(stopped);
    }
}
