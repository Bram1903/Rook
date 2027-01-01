/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.trading;

import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.predicate.DataComponentExactPredicate;

public record ItemCost(ItemType item, int count, DataComponentExactPredicate components) {}
