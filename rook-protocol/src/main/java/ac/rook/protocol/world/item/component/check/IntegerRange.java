/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.check;

public record IntegerRange(int min, int max) implements ValueCheck<Integer> {

    @Override
    public boolean accepts(Integer value) {
        return value >= min && value <= max;
    }
}
