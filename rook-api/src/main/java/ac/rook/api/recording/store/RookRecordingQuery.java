/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.store;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A query for recordings. At most one of {@link #id()}, {@link #playerId()} and {@link #playerName()} is present. If
 * none is, the query matches every recording. Immutable.
 *
 * @since 1.0.0
 */
@ApiStatus.Experimental
public final class RookRecordingQuery {

    /**
     * The maximum number of results.
     *
     * @since 1.0.0
     */
    public static final int MAX_RESULTS = 500;

    private final @Nullable String id;
    private final @Nullable UUID playerId;
    private final @Nullable String playerName;

    private RookRecordingQuery(@Nullable String id, @Nullable UUID playerId, @Nullable String playerName) {
        this.id = id;
        this.playerId = playerId;
        this.playerName = playerName;
    }

    /**
     * Creates a query for the newest recordings of all players.
     *
     * @return the query
     * @since 1.0.0
     */
    public static RookRecordingQuery newest() {
        return new RookRecordingQuery(null, null, null);
    }

    /**
     * Creates a query for one recording.
     *
     * @param id its {@link RookStoredRecording#id()}
     * @return the query
     * @since 1.0.0
     */
    public static RookRecordingQuery ofId(String id) {
        return new RookRecordingQuery(Objects.requireNonNull(id), null, null);
    }

    /**
     * Creates a query for the recordings of a player.
     *
     * @param playerId the player's UUID
     * @return the query
     * @since 1.0.0
     */
    public static RookRecordingQuery ofPlayer(UUID playerId) {
        return new RookRecordingQuery(null, Objects.requireNonNull(playerId), null);
    }

    /**
     * Creates a query for the recordings of every player who had this name.
     *
     * @param playerName the name, ignoring case
     * @return the query
     * @since 1.0.0
     */
    public static RookRecordingQuery ofPlayer(String playerName) {
        return new RookRecordingQuery(null, null, Objects.requireNonNull(playerName));
    }

    /**
     * Returns the id of the recording to find.
     *
     * @return the {@link RookStoredRecording#id()}, empty if the query has none
     * @since 1.0.0
     */
    public Optional<String> id() {
        return Optional.ofNullable(id);
    }

    /**
     * Returns the player whose recordings to find.
     *
     * @return the player's UUID, empty if the query has none
     * @since 1.0.0
     */
    public Optional<UUID> playerId() {
        return Optional.ofNullable(playerId);
    }

    /**
     * Returns the player name whose recordings to find.
     *
     * @return the name, which should be compared ignoring case, empty if the query has none
     * @since 1.0.0
     */
    public Optional<String> playerName() {
        return Optional.ofNullable(playerName);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RookRecordingQuery query
                && Objects.equals(query.id, id)
                && Objects.equals(query.playerId, playerId)
                && Objects.equals(query.playerName, playerName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, playerId, playerName);
    }

    @Override
    public String toString() {
        return "RookRecordingQuery[id=" + id + ", playerId=" + playerId + ", playerName=" + playerName + "]";
    }
}
