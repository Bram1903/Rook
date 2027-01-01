/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute;

import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.value.AttributeCalculation;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class AttributeRanges {
    private final Map<Attribute, RangedAttribute> ranges;
    private final AttributeCalculation calculation;

    public AttributeRanges(Map<Attribute, RangedAttribute> ranges, AttributeCalculation calculation) {
        this.ranges = ranges;
        this.calculation = calculation;
    }

    public @Nullable Double value(AttributeSnapshot snapshot) {
        RangedAttribute range = ranges.get(snapshot.attribute());
        return range == null ? null : calculation.value(snapshot.base(), snapshot.modifiers(), range);
    }
}
