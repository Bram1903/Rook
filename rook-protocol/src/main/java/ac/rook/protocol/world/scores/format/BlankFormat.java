/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores.format;

public final class BlankFormat implements NumberFormat {
    public static final BlankFormat INSTANCE = new BlankFormat();

    private BlankFormat() {}

    @Override
    public String toString() {
        return "BlankFormat";
    }
}
