/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.join;

import ac.rook.core.replay.scene.packet.ViewerEntityIds;
import ac.rook.core.replay.scene.translation.SceneTranslation;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.user.ProtocolUser;

import java.util.Optional;

// what a scene needs of its viewer. Where packets are translated, the data is the recorded client's
public record SceneViewer(ViewerEntityIds entityIds, GameData data, SceneTranslation translation) {

    public SceneViewer(ViewerEntityIds entityIds, GameData data) {
        this(entityIds, data, SceneTranslation.NONE);
    }

    public static Optional<SceneViewer> of(RecordedWorld world, ProtocolUser user) {
        return ViewerRegistries.canShow(world, user.data())
                ? Optional.of(new SceneViewer(new ViewerEntityIds(user.entityId()), user.data()))
                : Optional.empty();
    }

    // the recorded player may have come to a server with other data packs since
    public boolean shows(RecordedWorld world) {
        return translation == SceneTranslation.NONE
                ? ViewerRegistries.canShow(world, data)
                : ViewerRegistries.same(world, data);
    }
}
