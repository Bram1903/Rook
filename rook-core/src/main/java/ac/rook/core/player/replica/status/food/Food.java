/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.food;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.status.abilities.Abilities;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.Comparator;

@Getter(AccessLevel.PACKAGE)
public final class Food {

    static final int FULL = 20; // FoodData.foodLevel
    private static final int MIN_SPRINT_LEVEL = 7; // FoodData.hasEnoughFood, more than 6
    private static final Comparator<Integer> INTEGERS = Comparator.naturalOrder();

    private final SplitState<Integer> level;
    private final EatenFood eatenFood;

    @Getter(AccessLevel.NONE)
    private final Abilities abilities;

    public Food(Transactions transactions, Abilities abilities) {
        this.level = transactions.splitState(FULL);
        this.eatenFood = new EatenFood(transactions);
        this.abilities = abilities;
    }

    // FoodData.needsFood
    public boolean certainlyNeedsFood() {
        return level.max(INTEGERS) + eatenFood.pending() < FULL;
    }

    public TriState enoughToSprint() {
        boolean mayHaveEatenEnough = level.max(INTEGERS) + eatenFood.pending() >= MIN_SPRINT_LEVEL;
        return level.matches(food -> food >= MIN_SPRINT_LEVEL)
                .or(abilities.mayFly().is(true))
                .or(mayHaveEatenEnough ? TriState.UNKNOWN : TriState.FALSE);
    }
}
