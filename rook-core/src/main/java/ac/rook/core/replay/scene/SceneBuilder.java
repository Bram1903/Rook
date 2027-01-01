/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene;

import ac.rook.core.replay.scene.camera.RecordedColliders;
import ac.rook.core.replay.scene.camera.SceneCamera;
import ac.rook.core.replay.scene.camera.ThirdPersonCamera;
import ac.rook.core.replay.scene.player.RecordedPlayer;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// reads the file, so never on a server or a connection thread
public final class SceneBuilder {

    private final SceneContext context;

    public SceneBuilder(SceneContext context) {
        this.context = context;
    }

    public Optional<Scene> build(RecordedWorld world) throws IOException {
        Optional<CommonPlayerSpawnInfo> spawnInfo = world.level().spawnInfo();
        if (spawnInfo.isEmpty()) {
            return Optional.empty();
        }
        RecordedPlayer player = new RecordedPlayer(context, world);
        SceneCamera camera = new SceneCamera(
                new ThirdPersonCamera(context, new RecordedColliders(context, world)).behind(player.position()),
                player.viewerId());
        WorldPackets packets = new WorldPackets(context, world);
        return Optional.of(new Scene(spawnInfo.get(), camera, packets.level(), content(world, packets, player)));
    }

    public Optional<SceneChange> change(RecordedWorld from, RecordedWorld to) throws IOException {
        LevelDifference difference = new LevelDifference(context, from, to);
        if (!difference.canBeSent()) {
            return Optional.empty();
        }
        WorldPackets packets = new WorldPackets(context, to);
        List<ClientboundPacket> content = new ArrayList<>(difference.forgottenChunks());
        content.addAll(packets.level());
        content.addAll(packets.chunks(difference.changedChunks()));
        // after the chunks, so an entity stays where it was until then
        content.addAll(difference.removedCracks());
        content.add(difference.removedEntities());
        content.addAll(difference.removedPlayerInfos());
        content.addAll(entities(packets, new RecordedPlayer(context, to)));
        return Optional.of(new SceneChange(content));
    }

    private static List<ClientboundPacket> content(RecordedWorld world, WorldPackets packets, RecordedPlayer player)
            throws IOException {
        List<ClientboundPacket> content =
                new ArrayList<>(packets.chunks(world.level().chunks()));
        content.addAll(entities(packets, player));
        return content;
    }

    private static List<ClientboundPacket> entities(WorldPackets world, RecordedPlayer player) throws IOException {
        List<ClientboundPacket> entities = new ArrayList<>(world.playerInfos());
        entities.addAll(player.spawn());
        entities.addAll(world.entities());
        // ADD_ENTITY has a rotation in 256 steps
        entities.addAll(player.sync());
        return entities;
    }
}
