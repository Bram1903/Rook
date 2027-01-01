/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.data;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.registry.RegistryEntry;
import org.jspecify.annotations.Nullable;

public record TypedEntityData<T extends RegistryEntry>(
        @Nullable T type, CompoundTag tag) {}
