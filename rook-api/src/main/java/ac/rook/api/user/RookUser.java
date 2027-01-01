/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.user;

import ac.rook.api.alert.setting.RookAlertSettings;
import ac.rook.api.check.RookCheck;
import ac.rook.api.check.RookViolations;
import ac.rook.api.exemption.RookExemptions;
import ac.rook.api.mitigation.RookMitigations;
import ac.rook.api.replay.RookReplay;
import ac.rook.api.version.RookClientVersion;
import org.jetbrains.annotations.ApiStatus;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * A player, for the duration of one connection.
 *
 * <p>Safe from any thread. Its data stays available after the player leaves. A player who joins again gets a new user,
 * so store the {@link #uuid()} instead. Two users are equal if they belong to the same connection.
 *
 * @since 1.0.0
 */
@ApiStatus.NonExtendable
public interface RookUser {

    /**
     * Returns the player's UUID.
     *
     * @return the UUID
     * @since 1.0.0
     */
    UUID uuid();

    /**
     * Returns the player's name.
     *
     * @return the name
     * @since 1.0.0
     */
    String name();

    /**
     * Returns the Minecraft version of the player's client.
     *
     * @return the version
     * @since 1.0.0
     */
    RookClientVersion clientVersion();

    /**
     * Returns the brand of the client. The client can send any text of up to 32,767 characters, so check it before you
     * use it and do not parse it as MiniMessage.
     *
     * @return the brand, such as {@code vanilla} or {@code fabric}, empty if the client has not sent one
     * @since 1.0.0
     */
    Optional<String> brand();

    /**
     * Returns the mods in {@code mods.yml} that were detected on the client.
     *
     * @return an immutable snapshot of the names in {@code mods.yml}
     * @since 1.0.0
     */
    List<String> mods();

    /**
     * Returns the mouse sensitivity of the player, measured from their rotations. This usually takes a few seconds of
     * looking around. It is not available for players who use a controller or the cinematic camera.
     *
     * @return the sensitivity as in {@code options.txt}, from {@code 0} to {@code 1}, empty if it is not known yet. The
     *     game shows {@code 0.5} as 100%
     * @see ac.rook.api.user.event.RookSensitivityEvent
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    OptionalDouble sensitivity();

    /**
     * Returns whether the connection is open.
     *
     * @return {@code false} after the player left, even if they joined again
     * @since 1.0.0
     */
    boolean connected();

    /**
     * Returns whether packets to the player are held back because the client stopped responding.
     *
     * @return {@code true} if the connection is paused
     * @see ac.rook.api.limit.RookLimit#PAUSED_CONNECTION
     * @see ac.rook.api.limit.event.RookConnectionResumeEvent
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    boolean connectionPaused();

    /**
     * Returns the latency of the player, the round trip time over the last minute. A short lag spike does not affect
     * it.
     *
     * @return the latency, empty if it is not measured yet
     * @since 1.0.0
     */
    Optional<Duration> latency();

    /**
     * Returns the replay the player is watching.
     *
     * @return the replay, empty if they are not watching one
     * @see ac.rook.api.replay.event.RookReplayStartEvent
     * @see ac.rook.api.replay.event.RookReplayLeaveEvent
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    Optional<RookReplay> replay();

    /**
     * Returns the violations of the player on a check. Each flag adds one, and they decay over time. A flag that is
     * being handled right now may not be included.
     *
     * @param check the check
     * @return the violations, {@code 0} if there are none
     * @throws IllegalArgumentException if {@code check} is not one of {@link ac.rook.api.check.RookChecks#all()}
     * @since 1.0.0
     */
    int violations(RookCheck check);

    /**
     * Returns the violations of the player, to read, set or clear them.
     *
     * @return the violations
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookViolations violations();

    /**
     * Returns the number of flags of all checks since the player joined. Unlike violations, it does not decay and
     * cannot be cleared.
     *
     * @return the count, {@code 0} or more
     * @since 1.0.0
     */
    int flagCount();

    /**
     * Returns the mitigations of the player, to read or start one.
     *
     * @return the mitigations
     * @since 1.0.0
     */
    @ApiStatus.Experimental
    RookMitigations mitigations();

    /**
     * Returns the exemptions of the player, to read or start one.
     *
     * @return the exemptions
     * @since 1.0.0
     */
    RookExemptions exemptions();

    /**
     * Returns the alert settings of the player. They still need the permission of a feed to see its alerts.
     *
     * @return the alert settings
     * @since 1.0.0
     */
    RookAlertSettings alertSettings();
}
