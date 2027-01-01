/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate.component;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.predicate.DataComponentPredicateType;

import java.util.Map;
import java.util.Set;

public record PartialPredicates(Map<DataComponentPredicateType, Tag> partial, Set<DataComponentType<?>> anyValue) {}
