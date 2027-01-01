/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.replay;

import org.jetbrains.annotations.ApiStatus;

/**
 * The reason a player could not join a replay.
 *
 * <p>Later releases may add constants, so a {@code switch} needs a {@code default} branch.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public enum RookReplayFailure {
    /**
     * There is no recording with this id.
     *
     * @since 1.0.0
     */
    RECORDING_NOT_FOUND,

    /**
     * The recording is damaged or the storage did not respond.
     *
     * @since 1.0.0
     */
    RECORDING_NOT_READABLE,

    /**
     * The recorded player was not in a world after the start time.
     *
     * @since 1.0.0
     */
    NO_WORLD,

    /**
     * The player's client cannot show a recording of that Minecraft version.
     *
     * @since 1.0.0
     */
    UNSUPPORTED_CLIENT,

    /**
     * The recording needs data packs this server does not have.
     *
     * @since 1.0.0
     */
    OTHER_DATA_PACKS,

    /**
     * The player is already watching or joining a replay.
     *
     * @since 1.0.0
     */
    ALREADY_WATCHING,

    /**
     * The player is being recorded on request, and a replay would end the recording.
     *
     * @since 1.0.0
     */
    BEING_RECORDED,

    /**
     * The player is dead.
     *
     * @since 1.0.0
     */
    DEAD,

    /**
     * The limit of {@code recordings.max-replays} is reached.
     *
     * @since 1.0.0
     */
    TOO_MANY_REPLAYS,

    /**
     * A plugin cancelled the {@link ac.rook.api.replay.event.RookReplayStartEvent}.
     *
     * @since 1.0.0
     */
    CANCELLED,

    /**
     * The replay ended before the player joined it.
     *
     * @since 1.0.0
     */
    REPLAY_ENDED,

    /**
     * The player's client did not respond in time.
     *
     * @since 1.0.0
     */
    NO_RESPONSE,

    /**
     * The player left the server.
     *
     * @since 1.0.0
     */
    LEFT
}
