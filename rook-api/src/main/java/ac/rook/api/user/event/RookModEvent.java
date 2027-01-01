/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user.event;

import ac.rook.api.event.RookCancellable;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after a mod in {@code mods.yml} was detected on a player's client. If it is cancelled, the mod does not flag
 * or disconnect the player. It is still listed in {@link ac.rook.api.user.RookUser#mods()}.
 *
 * <p>Raised once per connection for each mod, whatever action it has in {@code mods.yml}. If the action is to flag, a
 * {@link ac.rook.api.check.event.RookFlagEvent} of the check {@code mod} follows.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookModEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns the detected mod.
     *
     * @return its name in {@code mods.yml}
     * @since 1.0.0
     */
    String mod();
}
