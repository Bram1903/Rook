/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.join;

import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.user.ProtocolUser;

import java.io.IOException;
import java.util.Optional;

public interface SceneJoin {

    Optional<SceneViewer> viewer(RecordedWorld world, ProtocolUser user) throws IOException;
}
