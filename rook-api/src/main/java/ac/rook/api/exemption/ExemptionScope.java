/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption;

import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookCheckCategory;
import ac.rook.api.limit.RookLimit;

import java.util.Optional;

record ExemptionScope(
        Optional<RookCheckCategory> category, Optional<RookCheck> check, boolean ofLimits, Optional<RookLimit> limit)
        implements RookExemptionScope {

    static final RookExemptionScope EVERY_CHECK =
            new ExemptionScope(Optional.empty(), Optional.empty(), false, Optional.empty());
    static final RookExemptionScope EVERY_LIMIT =
            new ExemptionScope(Optional.empty(), Optional.empty(), true, Optional.empty());

    @Override
    public boolean covers(RookCheck other) {
        if (ofLimits) {
            return false;
        }
        return check.map(other::equals).orElseGet(() -> category.isEmpty() || category.get() == other.category());
    }

    @Override
    public boolean covers(RookLimit other) {
        return ofLimits && (limit.isEmpty() || limit.get() == other);
    }

    @Override
    public String toString() {
        if (ofLimits) {
            return limit.map(of -> "limit " + of).orElse("every limit");
        }
        return check.map(of -> "check " + of.id())
                .or(() -> category.map(of -> "category " + of))
                .orElse("every check");
    }
}
