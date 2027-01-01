/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.packed;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

public record PackedRegistryEntry(
        Identifier identifier, @Nullable Tag data) {}
