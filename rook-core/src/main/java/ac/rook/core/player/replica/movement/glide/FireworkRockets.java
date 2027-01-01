/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.glide;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.Comparator;

public final class FireworkRockets {

    private static final Comparator<Integer> ORDER = Comparator.naturalOrder();

    @Getter(AccessLevel.PACKAGE)
    private final SplitState<Integer> attached;

    public FireworkRockets(Transactions transactions) {
        this.attached = transactions.splitState(0);
    }

    public int minAttached() {
        return attached.min(ORDER);
    }

    // the ping behind the oldest removed one that may still push. FireworkRocketEntity.tick pushes until its removal
    public long pendingEnd() {
        return attached.newest() < maxAttached() ? attached.pendingPing() : SplitState.CONFIRMED;
    }

    public int maxAttached() {
        return attached.max(ORDER);
    }
}
