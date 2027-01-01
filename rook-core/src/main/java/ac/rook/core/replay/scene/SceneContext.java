/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene;

import ac.rook.core.replay.recording.RecordingInfo;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.action.block.BlockSounds;
import ac.rook.core.replay.scene.join.SceneViewer;
import ac.rook.core.replay.scene.packet.ViewerEntityIds;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.packet.Packet;

public record SceneContext(
        RookProtocol rookProtocol, RecordingSource source, SceneViewer viewer, BlockSounds blockSounds) {

    public SceneContext of(SceneViewer another) {
        return new SceneContext(rookProtocol, source, another, blockSounds);
    }

    public RecordingInfo recording() {
        return source.info();
    }

    public ViewerEntityIds entityIds() {
        return viewer.entityIds();
    }

    public Packet decode(RecordedPacket packet, RecordedWorld world) {
        return packet.decode(rookProtocol.codec(), world.data());
    }
}
