/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene;

import ac.rook.core.replay.scene.camera.SceneCamera;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;

import java.util.List;

public record Scene(
        CommonPlayerSpawnInfo spawnInfo,
        SceneCamera camera,
        List<ClientboundPacket> level,
        List<ClientboundPacket> content) {}
