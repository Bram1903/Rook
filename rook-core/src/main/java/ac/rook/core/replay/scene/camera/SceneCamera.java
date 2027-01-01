/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.camera;

import ac.rook.core.replay.world.entity.move.EntityPosition;

public record SceneCamera(EntityPosition free, int playerId) {}
