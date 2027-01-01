/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The players Rook checks.
 *
 * <p>Safe from any thread. Players can be found from their {@link ac.rook.api.user.event.RookJoinEvent} until their
 * {@link ac.rook.api.user.event.RookQuitEvent}. Bedrock players and clients older than 1.21.4 are not checked, so they
 * are never found.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookUsers {

    /**
     * Lists the online players.
     *
     * @return an immutable snapshot
     * @since 1.0.0
     */
    List<RookUser> online();

    /**
     * Finds a player.
     *
     * @param player the player
     * @return the user, empty if not found
     * @since 1.0.0
     */
    Optional<RookUser> byPlayer(Player player);

    /**
     * Finds a player by UUID.
     *
     * @param uuid the UUID
     * @return the user, empty if not found
     * @since 1.0.0
     */
    Optional<RookUser> byUuid(UUID uuid);

    /**
     * Finds a player by name, ignoring case.
     *
     * @param name the name
     * @return the user, empty if not found
     * @since 1.0.0
     */
    Optional<RookUser> byName(String name);
}
