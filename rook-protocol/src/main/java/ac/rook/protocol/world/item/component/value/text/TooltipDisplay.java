/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.text;

import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public record TooltipDisplay(boolean splitLines, boolean hideTooltip, Set<DataComponentType<?>> hiddenComponents) {
    public TooltipDisplay {
        hiddenComponents = Collections.unmodifiableSet(new LinkedHashSet<>(hiddenComponents));
    }

    public TooltipDisplay withSplitLines(boolean splitLines) {
        return new TooltipDisplay(splitLines, hideTooltip, hiddenComponents);
    }
}
