/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.type;

import ac.rook.core.check.Check;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.direction.Rotation;

public interface RotationCheck extends Check {

    void rotation(RookPlayer player, Rotation rotation);
}
