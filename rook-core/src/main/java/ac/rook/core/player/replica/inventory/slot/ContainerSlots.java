/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.slot;

import org.jspecify.annotations.Nullable;

public interface ContainerSlots {

    int size();

    @Nullable
    Slot slot(int number);

    Slot carried();

    MenuStateId stateId();
}
