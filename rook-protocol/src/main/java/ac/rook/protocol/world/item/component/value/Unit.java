/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value;

public final class Unit {
    public static final Unit INSTANCE = new Unit();

    private Unit() {}

    @Override
    public String toString() {
        return "unit";
    }
}
