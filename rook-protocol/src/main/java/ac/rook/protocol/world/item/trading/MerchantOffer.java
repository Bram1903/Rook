/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.trading;

import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public record MerchantOffer(
        ItemCost costA,
        ItemStack result,
        @Nullable ItemCost costB,
        boolean outOfStock,
        int uses,
        int maxUses,
        int xp,
        int specialPriceDiff,
        float priceMultiplier,
        int demand) {}
