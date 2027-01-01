/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.exemption.event;

import ac.rook.api.event.RookCancellable;
import ac.rook.api.exemption.RookExemption;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before an exemption of a player starts.
 *
 * <p>Raised on the thread that called {@link ac.rook.api.exemption.RookExemptions#start}. The plugin that called it
 * receives the event too. Rook also starts exemptions for bypass permissions, on the player's connection thread. Not
 * raised for players who watch a replay.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookExemptionStartEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns the exemption.
     *
     * @return the exemption, equal to the one {@link ac.rook.api.exemption.RookExemptions#start} returns
     * @since 1.0.0
     */
    RookExemption exemption();
}
