/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition.read;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionContext;
import org.jspecify.annotations.Nullable;

// a reader gives null for data it cannot read, and never throws on what a server sent
public interface DefinitionReader<D> {
    @Nullable
    D read(Tag data, DefinitionContext context);
}
