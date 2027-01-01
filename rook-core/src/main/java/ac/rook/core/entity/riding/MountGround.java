/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;

// Entity.onGround of a mount: its own move sets it while its rider steers it, the updates of the server do otherwise
public final class MountGround {

    private final Transactions transactions;
    private final SplitState<Boolean> onGround;
    private boolean mayDiffer;
    private boolean mayBeIgnored; // the last update the client has

    public MountGround(Transactions transactions) {
        this.transactions = transactions;
        this.onGround = transactions.splitState(false);
    }

    public void sent(boolean value) {
        onGround.set(value);
        transactions.queueToPostPing(() -> mayBeIgnored = false);
    }

    // ClientPacketListener.handleMoveEntity ignores it where the player steers it
    public void driven(boolean value, boolean certainlySteered) {
        if (!certainlySteered) {
            onGround.set(value);
            mayDiffer = true;
            transactions.queueToPrePing(() -> mayBeIgnored |= onGround.is(true).isUnknown());
        }
    }

    // while the server moves it. An update that says the same as the last changes nothing, except where the player may
    // still drive it by the time it arrives
    public void moved(boolean value, boolean mayBeDriven) {
        if (mayDiffer || mayBeDriven || onGround.newest() != value) {
            mayDiffer = false;
            sent(value);
        }
    }

    public void steered(boolean value) {
        onGround.setByClient(value);
        mayDiffer = true;
        mayBeIgnored = false;
    }

    public TriState onGround() {
        return mayBeIgnored ? TriState.UNKNOWN : onGround.is(true);
    }
}
