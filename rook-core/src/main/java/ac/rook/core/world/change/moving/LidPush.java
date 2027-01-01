/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.moving;

import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Box;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface LidPush {

    // opened reaches as far as it can push, to any side where the facing is not known
    void push(Box opened, @Nullable Direction facing);
}
