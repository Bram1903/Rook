/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate;

import java.util.List;

public record AdventureModePredicate(List<BlockPredicate> predicates, boolean showInTooltip) {
    public AdventureModePredicate {
        predicates = List.copyOf(predicates);
    }

    public static AdventureModePredicate of(List<BlockPredicate> predicates) {
        return new AdventureModePredicate(predicates, true);
    }

    public AdventureModePredicate withShowInTooltip(boolean showInTooltip) {
        return new AdventureModePredicate(predicates, showInTooltip);
    }
}
