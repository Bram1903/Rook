/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.info;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// an entry of ClientPacketListener.playerInfoMap. A player entity keeps the one it first found for good
public final class PlayerInfo {

    @Getter
    private final String name;

    private @Nullable SplitState<Boolean> spectator;

    PlayerInfo(String name) {
        this.name = name;
    }

    // AbstractClientPlayer.isSpectator
    public TriState spectator() {
        return spectator == null ? TriState.FALSE : spectator.is(true);
    }

    public boolean newestSpectator() {
        return spectator != null && spectator.newest();
    }

    void updateGameMode(GameMode mode, Transactions transactions) {
        boolean spectating = GameMode.SPECTATOR.equals(mode);
        if (spectating == newestSpectator()) {
            return;
        }
        if (spectator == null) {
            spectator = transactions.splitState(false);
        }
        spectator.set(spectating);
    }
}
