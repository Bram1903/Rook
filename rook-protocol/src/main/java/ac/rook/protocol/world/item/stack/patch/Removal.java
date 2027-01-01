/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack.patch;

import ac.rook.protocol.world.item.component.ResolvedComponent;
import org.jspecify.annotations.Nullable;

public record Removal(int id, @Nullable ResolvedComponent<?> component) implements PatchEntry {}
