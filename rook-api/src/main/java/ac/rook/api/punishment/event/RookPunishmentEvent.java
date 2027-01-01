/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.punishment.event;

import ac.rook.api.event.RookCancellable;
import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Raised before a punishment runs. If it is cancelled, the command does not run and the violations of the player do not
 * change.
 *
 * <p>It is a {@link RookCheckPunishmentEvent} or a {@link RookPluginPunishmentEvent}. The command runs later on the
 * server thread, or the global region on Folia.
 *
 * {@snippet :
 * rook.events().subscribe(plugin, RookPunishmentEvent.class, event -> {
 *     if (event.type() == RookPunishmentType.BAN) {
 *         event.command("tempban %rk_player% 30d Unfair advantage");
 *     }
 * }); }
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookPunishmentEvent extends RookUserEvent, RookCancellable {

    /**
     * Returns the type of the punishment.
     *
     * @return the type
     * @since 1.0.0
     */
    RookPunishmentType type();

    /**
     * Returns the command that will run as the console.
     *
     * @return the command with its placeholders replaced, without a slash
     * @since 1.0.0
     */
    String command();

    /**
     * Changes the command. Its {@code %rk_name%} placeholders are replaced. The {@link #type()} does not change.
     *
     * @param command the command, without a slash
     * @throws IllegalArgumentException if {@code command} is blank
     * @throws IllegalStateException if the event can no longer be changed, see {@link #cancelled(boolean)}
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    void command(String command);
}
