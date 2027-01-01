/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.check;

import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Optional;

/**
 * The checks of Rook.
 *
 * <p>Safe from any thread. The checks do not change while the server runs.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookChecks {

    /**
     * Lists every check, always in the same order.
     *
     * @return an immutable list
     * @since 1.0.0
     */
    List<RookCheck> all();

    /**
     * Finds a check by its id.
     *
     * @param id the check's id, such as {@code slot.attack}
     * @return the check, empty if there is none with this id
     * @since 1.0.0
     */
    Optional<RookCheck> byId(String id);
}
