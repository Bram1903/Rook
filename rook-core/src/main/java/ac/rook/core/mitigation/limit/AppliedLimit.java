/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import ac.rook.core.alert.PlayerStats;

import java.util.UUID;

public record AppliedLimit(
        UUID uniqueId,
        String player,
        String client,
        PlayerStats stats,
        Limit limit,
        LimitAction action,
        String detail) {}
