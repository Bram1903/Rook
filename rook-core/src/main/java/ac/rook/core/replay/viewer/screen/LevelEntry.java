/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.screen;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.view.ClientTickRate;
import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.core.replay.viewer.client.ViewerPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateMobEffect;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// takes the client into the level of a scene
final class LevelEntry {

    // ClientPacketListener.handleRespawn makes a new level only where the dimension's name changes
    private static final Dimension FIRST = new Dimension(Identifier.parse("rook:replay"));
    private static final Dimension SECOND = new Dimension(Identifier.parse("rook:replay_again"));

    private final ViewerClient client;
    private final ViewerPosition position;
    private Dimension dimension = SECOND;

    LevelEntry(ViewerClient client, ViewerPosition position) {
        this.client = client;
        this.position = position;
    }

    List<ClientboundPacket> packets(Scene scene) {
        dimension = FIRST.equals(dimension) ? SECOND : FIRST;
        List<ClientboundPacket> packets = new ArrayList<>();
        packets.add(respawn(scene.spawnInfo()));
        packets.addAll(ClientTickRate.NORMAL.packets(client.rookProtocol()));
        packets.add(position.teleport(scene.camera().free()));
        packets.addAll(scene.level());
        packets.add(nightVision());
        packets.add(showLevel());
        return packets;
    }

    private Respawn respawn(CommonPlayerSpawnInfo spawnInfo) {
        Respawn respawn = client.packet(Play.Clientbound.RESPAWN);
        respawn.commonPlayerSpawnInfo(spawnInfo
                .withDimension(dimension)
                .withGameMode(GameMode.ADVENTURE)
                .withLastDeathLocation(null));
        respawn.dataToKeep(Set.of());
        return respawn;
    }

    // a recording has no light
    private UpdateMobEffect nightVision() {
        UpdateMobEffect effect = client.packet(Play.Clientbound.UPDATE_MOB_EFFECT);
        effect.entityId(client.entityId());
        effect.effect(MobEffect.NIGHT_VISION);
        effect.amplifier(0);
        effect.duration(UpdateMobEffect.INFINITE_DURATION);
        effect.ambient(false);
        effect.visible(false);
        effect.showIcon(false);
        effect.blend(false);
        return effect;
    }

    private GameEvent showLevel() {
        GameEvent event = client.packet(Play.Clientbound.GAME_EVENT);
        event.event(GameEvent.Type.LEVEL_CHUNKS_LOAD_START);
        event.parameter(0.0F);
        return event;
    }
}
