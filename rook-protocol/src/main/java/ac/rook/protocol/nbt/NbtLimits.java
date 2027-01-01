/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

public record NbtLimits(long quota, int depth) {
    public static final NbtLimits PACKET = new NbtLimits(2_097_152, 512);
    public static final NbtLimits TRUSTED = new NbtLimits(Long.MAX_VALUE, 512);
}
