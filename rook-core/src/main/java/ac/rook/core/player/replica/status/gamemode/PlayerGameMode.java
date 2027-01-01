/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.gamemode;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import lombok.Getter;

public final class PlayerGameMode {

    @Getter
    private final SplitState<GameMode> state;

    public PlayerGameMode(Transactions transactions) {
        this.state = transactions.splitState(GameMode.SURVIVAL);
    }

    public TriState is(GameMode mode) {
        return state.is(mode);
    }

    // GameType.isSurvival, neither creative nor spectator
    public TriState isSurvival() {
        return is(GameMode.CREATIVE).or(is(GameMode.SPECTATOR)).not();
    }
}
