/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack.patch;

import ac.rook.protocol.world.item.component.ResolvedComponent;

public sealed interface AddedEntry extends PatchEntry permits EncodedValue, SetValue {

    ResolvedComponent<?> component();

    Object value();

    @Override
    default int id() {
        return component().id();
    }
}
