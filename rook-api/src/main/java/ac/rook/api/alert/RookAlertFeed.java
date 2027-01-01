/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.alert;

/**
 * A type of alert staff can turn on. Each has its own command, permission and event.
 *
 * <p>The event is raised even if nobody has the feed on.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
public enum RookAlertFeed {

    /**
     * Players who are likely cheating. Toggled with {@code /rook alerts}, needs {@code rook.alerts}.
     *
     * <p>Raised as {@link ac.rook.api.alert.event.RookCheckAlertEvent}, or as
     * {@link ac.rook.api.alert.event.RookPluginAlertEvent} if a plugin sent the alert.
     *
     * @since 1.0.0
     */
    CHECKS,

    /**
     * Every flag of every check. Toggled with {@code /rook verbose}, needs {@code rook.command.verbose}. Staff who have
     * this on do not get the same flags from {@link #CHECKS} as well.
     *
     * <p>Raised as {@link ac.rook.api.alert.event.RookVerboseAlertEvent}.
     *
     * @since 1.0.0
     */
    VERBOSE,

    /**
     * Mitigations of a second or longer. Toggled with {@code /rook mitigations}, needs
     * {@code rook.command.mitigations}.
     *
     * <p>Raised as {@link ac.rook.api.alert.event.RookMitigationAlertEvent}.
     *
     * @since 1.0.0
     */
    MITIGATIONS,

    /**
     * Applied connection limits. Toggled with {@code /rook connection}, needs {@code rook.command.connection}.
     *
     * <p>Raised as {@link ac.rook.api.alert.event.RookConnectionAlertEvent}.
     *
     * @since 1.0.0
     */
    CONNECTION
}
