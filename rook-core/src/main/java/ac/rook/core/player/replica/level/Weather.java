/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.level;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import lombok.Getter;

import java.util.function.Predicate;

@Getter
public final class Weather {

    private static final float RAINING_ABOVE = 0.2F; // Level.isRaining
    private static final Predicate<Float> RAINING = level -> level > RAINING_ABOVE;

    private final SplitState<Float> rainLevel;
    private final SplitState<Boolean> canHaveWeather;

    public Weather(Transactions transactions) {
        this.rainLevel = transactions.splitState(0.0F);
        this.canHaveWeather = transactions.splitState(true);
    }

    public TriState isRaining() {
        return canHaveWeather.is(true).and(rainLevel.matches(RAINING));
    }
}
