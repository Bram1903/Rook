/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.health;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;

// DeathScreen, which only a new player closes, and WinScreen, which requests one respawn and stays open under one
public final class RespawnScreen {

    private static final int BUTTON_DELAY = 20; // DeathScreen.tick
    private static final long NOT_OPENED = Long.MIN_VALUE;

    private final Transactions transactions;
    private final ClientTicks ticks;
    private final SplitState<Boolean> death;
    private final SplitState<Boolean> showsDeath; // LocalPlayer.shouldShowDeathScreen

    private long earliestOpened = NOT_OPENED;
    private int credits;

    RespawnScreen(Transactions transactions, ClientTicks ticks) {
        this.transactions = transactions;
        this.ticks = ticks;
        this.death = transactions.splitState(false);
        this.showsDeath = transactions.splitState(true);
    }

    public boolean mayBeOpen() {
        return death.is(true).canBeTrue() || credits > 0;
    }

    public boolean buttonsInactive() {
        return credits == 0
                && showsDeath.is(true).isTrue()
                && earliestOpened != NOT_OPENED
                && ticks.count() - earliestOpened < BUTTON_DELAY;
    }

    void died() {
        death.set(true);
        transactions.queueToPrePing(() -> {
            if (earliestOpened == NOT_OPENED) {
                earliestOpened = ticks.count();
            }
        });
    }

    void showsDeath(boolean shows) {
        showsDeath.set(shows);
    }

    void won() {
        credits++;
    }

    void newPlayer() {
        death.set(false);
        transactions.queueToPostPing(() -> earliestOpened = NOT_OPENED);
    }

    void respawnRequested() {
        if (credits > 0 && death.is(true).isFalse()) {
            credits--;
        }
    }
}
