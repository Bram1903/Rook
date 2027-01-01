/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.packet;

import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;

// a type no list names acts on the recorded client itself or outlives the replay
public final class ViewerPacketTypes {

    private static final PacketTypes<ClientboundPacket> LEVEL = PacketTypes.of(
            Play.Clientbound.SET_CHUNK_CACHE_CENTER,
            Play.Clientbound.SET_CHUNK_CACHE_RADIUS,
            Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT,
            Play.Clientbound.FORGET_LEVEL_CHUNK,
            Play.Clientbound.CHUNKS_BIOMES,
            Play.Clientbound.BLOCK_UPDATE,
            Play.Clientbound.SECTION_BLOCKS_UPDATE,
            Play.Clientbound.BLOCK_ENTITY_DATA,
            Play.Clientbound.BLOCK_EVENT,
            Play.Clientbound.BLOCK_DESTRUCTION,
            Play.Clientbound.GAME_EVENT,
            Play.Clientbound.SET_TIME,
            Play.Clientbound.INITIALIZE_BORDER,
            Play.Clientbound.SET_BORDER_CENTER,
            Play.Clientbound.SET_BORDER_SIZE,
            Play.Clientbound.SET_BORDER_LERP_SIZE,
            Play.Clientbound.SET_BORDER_WARNING_DELAY,
            Play.Clientbound.SET_BORDER_WARNING_DISTANCE);

    private static final PacketTypes<ClientboundPacket> ENTITIES = PacketTypes.of(
            Play.Clientbound.PLAYER_INFO_UPDATE,
            Play.Clientbound.PLAYER_INFO_REMOVE,
            Play.Clientbound.ADD_ENTITY,
            Play.Clientbound.ADD_EXPERIENCE_ORB,
            Play.Clientbound.REMOVE_ENTITIES,
            Play.Clientbound.MOVE_ENTITY_POS,
            Play.Clientbound.MOVE_ENTITY_POS_ROT,
            Play.Clientbound.MOVE_ENTITY_ROT,
            Play.Clientbound.MOVE_MINECART_ALONG_TRACK,
            Play.Clientbound.ENTITY_POSITION_SYNC,
            Play.Clientbound.TELEPORT_ENTITY,
            Play.Clientbound.ROTATE_HEAD,
            Play.Clientbound.SET_ENTITY_MOTION,
            Play.Clientbound.ADD_ENTITY_MOTION,
            Play.Clientbound.SET_ENTITY_DATA,
            Play.Clientbound.SET_ENTITY_LINK,
            Play.Clientbound.SET_EQUIPMENT,
            Play.Clientbound.SET_PASSENGERS,
            Play.Clientbound.UPDATE_ATTRIBUTES,
            Play.Clientbound.UPDATE_MOB_EFFECT,
            Play.Clientbound.REMOVE_MOB_EFFECT,
            Play.Clientbound.PROJECTILE_POWER,
            Play.Clientbound.ENTITY_EVENT,
            Play.Clientbound.ANIMATE,
            Play.Clientbound.SWING_ANIMATION,
            Play.Clientbound.HURT_ANIMATION,
            Play.Clientbound.DAMAGE_EVENT,
            Play.Clientbound.TAKE_ITEM_ENTITY);

    public static final PacketTypes<ClientboundPacket> STATE = PacketTypes.of(LEVEL, ENTITIES);

    // left out at a fast speed
    public static final PacketTypes<ClientboundPacket> MOMENTS = PacketTypes.of(
            Play.Clientbound.ADD_TRANSIENT_BLOCK,
            Play.Clientbound.LEVEL_EVENT,
            Play.Clientbound.SOUND,
            Play.Clientbound.SOUND_ENTITY,
            Play.Clientbound.STOP_SOUND);

    static final PacketTypes<ClientboundPacket> PARTICLES =
            PacketTypes.of(Play.Clientbound.EXPLODE, Play.Clientbound.LEVEL_PARTICLES);

    private ViewerPacketTypes() {}
}
