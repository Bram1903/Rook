/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user.event;

import org.jetbrains.annotations.ApiStatus;

/**
 * Raised after a player joined. From now on {@link ac.rook.api.user.RookUsers} finds them.
 *
 * <p>Raised once per connection.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookJoinEvent extends RookUserEvent {}
