/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.translation;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.SceneChange;
import ac.rook.core.replay.scene.view.SceneOutput;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class TranslatedScenes implements SceneTranslation {

    private final RookProtocol rookProtocol;
    private final TranslatedPackets packets;
    private int sceneCount;

    TranslatedScenes(RookProtocol rookProtocol, TranslatedPackets packets) {
        this.rookProtocol = rookProtocol;
        this.packets = packets;
    }

    @Override
    public Scene translate(Scene scene) throws IOException {
        CommonPlayerSpawnInfo spawnInfo = null;
        List<ClientboundPacket> level = new ArrayList<>();
        for (ClientboundPacket packet : packets.of(List.of(respawn(scene.spawnInfo())))) {
            if (packet instanceof Respawn respawn) {
                spawnInfo = respawn.commonPlayerSpawnInfo();
            } else {
                level.add(packet);
            }
        }
        if (spawnInfo == null) {
            throw new IOException("Failed to translate a scene: its level was lost");
        }
        level.addAll(packets.of(scene.level()));
        return new Scene(spawnInfo, scene.camera(), level, packets.of(scene.content()));
    }

    SceneChange translate(SceneChange change) throws IOException {
        return new SceneChange(packets.of(change.content()));
    }

    @Override
    public SceneOutput wrap(SceneOutput output) {
        return new TranslatedOutput(this, packets, output);
    }

    // another dimension each time, or the translator keeps the entities of the scene before
    private Respawn respawn(CommonPlayerSpawnInfo spawnInfo) {
        Respawn respawn = rookProtocol.packet(Play.Clientbound.RESPAWN);
        Identifier name = Identifier.parse("rook:scene_" + sceneCount++);
        respawn.commonPlayerSpawnInfo(spawnInfo.withDimension(new Dimension(name)));
        respawn.dataToKeep(Set.of());
        return respawn;
    }
}
