/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.spin;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class SpinAttack {

    private final SplitState<Boolean> autoSpinAttack;

    @Setter(AccessLevel.PACKAGE)
    private RiptideRelease lastRelease = RiptideRelease.NONE;

    public SpinAttack(Transactions transactions) {
        this.autoSpinAttack = transactions.splitState(false);
    }
}
