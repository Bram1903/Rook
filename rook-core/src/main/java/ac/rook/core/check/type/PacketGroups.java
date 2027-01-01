/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.type;

import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.PacketTypes;

import java.util.Set;

public final class PacketGroups {

    private static final Set<PacketType<?>> OTHER_THREADS = Set.of(
            Play.Serverbound.KEEP_ALIVE,
            Play.Serverbound.CUSTOM_PAYLOAD,
            Play.Serverbound.COOKIE_RESPONSE,
            Play.Serverbound.RESOURCE_PACK);

    public static final PacketTypes<ServerboundPacket> EVERY = PacketTypes.of(Play.Serverbound.types());
    // ClientCommonPacketListenerImpl.handleKeepAlive runs on the network thread, so its packet may come between two
    // that the game sends at once, and so may the payload of a mod
    public static final PacketTypes<ServerboundPacket> GAME_THREAD = PacketTypes.of(Play.Serverbound.types().stream()
            .filter(type -> !OTHER_THREADS.contains(type))
            .toList());

    public static final PacketTypes<ServerboundPacket> ACTIONS = PacketTypes.of(
            Play.Serverbound.ATTACK,
            Play.Serverbound.INTERACT,
            Play.Serverbound.USE_ITEM,
            Play.Serverbound.USE_ITEM_ON,
            Play.Serverbound.PLAYER_ACTION,
            Play.Serverbound.PICK_ITEM_FROM_BLOCK,
            Play.Serverbound.PICK_ITEM_FROM_ENTITY);

    private PacketGroups() {}
}
