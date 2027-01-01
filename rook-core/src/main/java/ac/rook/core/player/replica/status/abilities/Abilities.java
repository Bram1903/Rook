/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.abilities;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class Abilities {

    static final float DEFAULT_WALKING_SPEED = 0.1F; // Abilities.walkingSpeed
    static final float DEFAULT_FLYING_SPEED = 0.05F; // Abilities.flyingSpeed

    private final SplitState<Boolean> flying;
    private final SplitState<Boolean> mayFly;
    private final SplitState<Boolean> instabuild;
    private final SplitState<Float> walkingSpeed;
    private final SplitState<Float> flyingSpeed;
    private final SplitState<Boolean> flyingSpeedScrolled; // MouseHandler.onScroll, which a spectator never sends

    @Setter(AccessLevel.PACKAGE)
    private TriState flyingRepeated = TriState.FALSE;

    @Setter(AccessLevel.PACKAGE)
    private TriState flyingAllowed = TriState.TRUE;

    @Setter(AccessLevel.PACKAGE)
    private boolean startedFlyingThisTick;

    @Setter(AccessLevel.PACKAGE)
    private boolean stoppedFlyingThisTick;

    public Abilities(Transactions transactions) {
        this.flying = transactions.splitState(false);
        this.mayFly = transactions.splitState(false);
        this.instabuild = transactions.splitState(false);
        this.walkingSpeed = transactions.splitState(DEFAULT_WALKING_SPEED);
        this.flyingSpeed = transactions.splitState(DEFAULT_FLYING_SPEED);
        this.flyingSpeedScrolled = transactions.splitState(false);
    }
}
