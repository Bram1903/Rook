/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.layout;

public record Offset(
        float maxHorizontalOffset, float maxVerticalOffset, boolean movesOutlineShape, boolean movesCollisionShape) {

    private static final int X_SHIFT = 0;
    private static final int Y_SHIFT = 4;
    private static final int Z_SHIFT = 8;
    private static final long FOUR_BITS = 15L;

    public double x(int blockX, int blockZ) {
        return horizontal(seed(blockX, blockZ), X_SHIFT);
    }

    // the float itself is multiplied, so a largest offset of 0.2 is not the double 0.2
    public double y(int blockX, int blockZ) {
        return maxVerticalOffset == 0.0F ? 0.0 : (sixteenth(seed(blockX, blockZ), Y_SHIFT) - 1.0) * maxVerticalOffset;
    }

    public double z(int blockX, int blockZ) {
        return horizontal(seed(blockX, blockZ), Z_SHIFT);
    }

    // BlockBehaviour.OffsetType: the quotient is a float and the rest a double
    private double horizontal(long seed, int shift) {
        return Math.clamp((sixteenth(seed, shift) - 0.5) * 0.5, -maxHorizontalOffset, maxHorizontalOffset);
    }

    private static float sixteenth(long seed, int shift) {
        return (float) (seed >> shift & FOUR_BITS) / 15.0F;
    }

    // Mth.getSeed at a height of 0, whose first product is an int that overflows before it is widened
    private static long seed(int blockX, int blockZ) {
        int overflowed = blockX * 3_129_871;
        long mixed = overflowed ^ blockZ * 116_129_781L;
        return (mixed * mixed * 42_317_861L + mixed * 11L) >> 16;
    }
}
