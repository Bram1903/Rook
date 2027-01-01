/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack;

import ac.rook.protocol.world.item.component.DataComponentPatch;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.Collection;
import java.util.List;

public record StackPatch(Collection<DataComponentType<?>> added, Collection<DataComponentType<?>> removed)
        implements DataComponentPatch {

    public StackPatch {
        added = List.copyOf(added);
        removed = List.copyOf(removed);
    }
}
