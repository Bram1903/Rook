/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.vector;

public record Vector3f(float x, float y, float z) {
    public boolean finite() {
        return Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z);
    }
}
