/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.punishment.event;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.user.event.RookUserEvent;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.Optional;

/**
 * Raised after another plugin or the server punished a player.
 *
 * <p>Not raised for a kick that is not a punishment, such as a timeout.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
@ApiStatus.NonExtendable
public interface RookExternalPunishmentEvent extends RookUserEvent {

    /**
     * Returns the type of the punishment.
     *
     * @return the type
     * @since 1.0.0
     */
    RookPunishmentType type();

    /**
     * Returns the reason of the punishment.
     *
     * @return the reason, empty if none was given
     * @since 1.0.0
     */
    String reason();

    /**
     * Returns the duration of the punishment.
     *
     * @return the duration, empty for a kick or a permanent punishment
     * @since 1.0.0
     */
    Optional<Duration> duration();

    /**
     * Returns the plugin that punished the player.
     *
     * @return the name of the plugin, such as {@code LiteBans}, or {@code Server} for the commands of the server
     * @since 1.0.0
     */
    String source();

    /**
     * Returns who issued the punishment.
     *
     * @return the name of the staff member or the console, empty if unknown
     * @since 1.0.0
     */
    Optional<String> issuedBy();
}
