/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload;

public record BrandPayload(String brand) {
    public static BrandPayload of(String brand) {
        if (brand.length() > Short.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Expected a brand of at most " + Short.MAX_VALUE + " characters but got " + brand.length());
        }
        return new BrandPayload(brand);
    }
}
