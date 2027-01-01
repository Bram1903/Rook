/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.punishment;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.user.RookUser;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;

/**
 * Punishes players with the {@code commands} in {@code checks.yml}. This also works if {@code checks.punish} is off.
 *
 * <p>A punishment raises a {@link ac.rook.api.punishment.event.RookPluginPunishmentEvent}, which other plugins may
 * cancel. The command then runs as the console on the server thread, or the global region on Folia. Players who left
 * can still be punished. A kick or ban clears the violations of the player.
 *
 * <p>Safe from any thread.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookPunishments {

    /**
     * Returns the punishment commands in {@code checks.yml}.
     *
     * @return an immutable map from the name of each command to its type, in the order of the file
     * @since 1.0.0
     */
    Map<String, RookPunishmentType> commands();

    /**
     * Punishes a player with the first command of a type.
     *
     * @param plugin the plugin. Its name fills the {@code %rk_category%} placeholder
     * @param user the player to punish
     * @param type the type
     * @param alert the values for the placeholders of the command
     * @return {@code false} if another plugin cancelled the punishment
     * @throws IllegalArgumentException if there is no command of this type
     * @since 1.0.0
     */
    boolean punish(Plugin plugin, RookUser user, RookPunishmentType type, RookPluginAlert alert);

    /**
     * Punishes a player with a command.
     *
     * @param plugin the plugin. Its name fills the {@code %rk_category%} placeholder
     * @param user the player to punish
     * @param command the name of the command, such as {@code ban}
     * @param alert the values for the placeholders of the command
     * @return {@code false} if another plugin cancelled the punishment
     * @throws IllegalArgumentException if there is no command with this name
     * @since 1.0.0
     */
    boolean punish(Plugin plugin, RookUser user, String command, RookPluginAlert alert);
}
