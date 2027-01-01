/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.variant.painting;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;

public record PaintingVariant(Identifier identifier) implements RegistryEntry, PaintingVariants {}
