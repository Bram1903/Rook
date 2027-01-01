/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.punishment;

/**
 * The type of a punishment. For a command in {@code checks.yml} it is taken from its name, such as {@code ban}, or from
 * a tag before the command, such as {@code [ban]}.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
public enum RookPunishmentType {

    /**
     * The player is warned.
     *
     * @since 1.0.0
     */
    WARNING,

    /**
     * The player is muted.
     *
     * @since 1.0.0
     */
    MUTE,

    /**
     * The player is kicked.
     *
     * @since 1.0.0
     */
    KICK,

    /**
     * The player is banned.
     *
     * @since 1.0.0
     */
    BAN,

    /**
     * Any other command.
     *
     * @since 1.0.0
     */
    OTHER
}
