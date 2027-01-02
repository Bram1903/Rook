/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.load;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import lombok.AccessLevel;
import lombok.Getter;

public final class ClientLoad {

    private static final int TIMEOUT_TICKS = 60; // Player.clientLoadedTimeoutTimer
    private static final int WAIT_TICKS = 610; // LevelLoadTracker.CLIENT_WAIT_TIMEOUT_MS and LEVEL_LOAD_CLOSE_DELAY_MS

    private final ClientTicks ticks;

    @Getter(AccessLevel.PACKAGE)
    private final SplitState<Boolean> playerLoadedSent;

    private final boolean timesOut;
    private long newPlayerTick;
    private long loadedTick = -1;
    private boolean respawned;
    private boolean chunksLoadStarted;

    // a client without its loading screen may click ahead of its PLAYER_LOADED
    @Getter
    private boolean screenClosed;

    public ClientLoad(Transactions transactions, ClientTicks ticks, Protocol protocol) {
        this.ticks = ticks;
        this.playerLoadedSent = transactions.splitState(true);
        this.timesOut = !protocol.isAtLeast(Release.V1_21_11);
    }

    public TriState loaded() {
        TriState sent = playerLoadedSent.is(true);
        if (sent.isFalse() && (respawned || mayHaveTimedOut())) {
            return TriState.UNKNOWN;
        }
        return sent;
    }

    private boolean mayHaveTimedOut() {
        return timesOut && newPlayerTicks() >= TIMEOUT_TICKS;
    }

    private long newPlayerTicks() {
        return ticks.count() - newPlayerTick + 1;
    }

    // Player.tickClientLoadTimeout, and from 1.21.11 LevelLoadTracker: the client ticks its player by now, whatever it
    // sent
    private boolean timedOut() {
        long ticks = newPlayerTicks();
        return timesOut ? ticks > TIMEOUT_TICKS : chunksLoadStarted && ticks > WAIT_TICKS;
    }

    // LocalPlayer.tick, which sends the player's own moves and rotations
    public boolean ticksPlayer() {
        return loaded().isTrue() || timedOut();
    }

    // a new player ticks for the first time in the tick that sends PLAYER_LOADED
    public boolean loadedThisTick() {
        return loadedTick == ticks.count();
    }

    // as loadedThisTick, once the tick has ended
    public boolean loadedLastTick() {
        return loadedTick == ticks.count() - 1;
    }

    public boolean loading() {
        return newPlayerTicks() < TIMEOUT_TICKS && !playerLoadedSent.is(true).isTrue();
    }

    public void closeScreen() {
        screenClosed = true;
    }

    boolean loadedUnsent() {
        return loaded().isUnknown();
    }

    void newPlayerTick(long tick) {
        newPlayerTick = tick;
    }

    void playerLoaded() {
        if (!playerLoadedSent.is(true).isTrue()) {
            loadedTick = ticks.count();
        }
    }

    void chunksLoadStarted(boolean started) {
        chunksLoadStarted = started;
    }

    void respawned(boolean respawned) {
        this.respawned = respawned;
        chunksLoadStarted = false;
        screenClosed = false;
    }
}
