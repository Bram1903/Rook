/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.placeholder;

import ac.rook.api.RookRegistration;
import ac.rook.api.user.RookUser;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Optional;

/**
 * The {@code %rk_name%} placeholders of Rook and of plugins. With PlaceholderAPI they are also available as
 * {@code %rook_name%}.
 *
 * <p>Safe from any thread. The placeholders of Rook are:
 *
 * <ul>
 *   <li>{@code player}, {@code uuid}, {@code brand} and {@code server_name}
 *   <li>{@code client} and {@code version}, the Minecraft version of the client
 *   <li>{@code latency}, in milliseconds, empty until it is measured
 *   <li>{@code flags}, see {@link ac.rook.api.user.RookUser#flagCount()}
 *   <li>{@code violations_<check>}, the violations of a check by its id, such as {@code violations_slot.attack}
 * </ul>
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookPlaceholders {

    /**
     * Lists the names of all placeholders, starting with those of Rook.
     *
     * @return an immutable snapshot
     * @since 1.0.0
     */
    List<String> names();

    /**
     * Returns the value of a placeholder for a player.
     *
     * @param user the player
     * @param name the name without {@code %rk_} and {@code %}, such as {@code client}
     * @return the value, empty if the placeholder does not exist or threw an exception
     * @since 1.0.0
     */
    Optional<String> value(RookUser user, String name);

    /**
     * Registers a placeholder.
     *
     * @param plugin the plugin
     * @param name the name, in lowercase letters, digits and underscores
     * @param placeholder the placeholder
     * @return the registration
     * @throws IllegalArgumentException if the name has other characters or belongs to a placeholder of Rook
     * @throws IllegalStateException if the name is already taken or the plugin is not enabled
     * @since 1.0.0
     */
    RookRegistration register(Plugin plugin, String name, RookPlaceholder placeholder);
}
