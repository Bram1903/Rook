/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.condition.PossibleConditions;
import ac.rook.core.simulation.input.horizontal.Sprint;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.KnockbackBranch;
import ac.rook.protocol.world.entity.player.input.Input;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public final class Branches {

    private static final int MAX_BRANCHES = 1024;

    private final List<Branch> branches = new ArrayList<>(List.of(new Branch()));
    private final PossibleConditions conditions;
    private final KnockbackBranch knockback = new KnockbackBranch();

    @Getter
    private int count;

    public Branches(Sprint sprint) {
        this.conditions = new PossibleConditions(sprint);
    }

    public boolean simulate(Tick tick, PossibleVelocities start) {
        if (fill(tick, start)) {
            return true;
        }
        start.merge();
        return fill(tick, start);
    }

    private boolean fill(Tick tick, PossibleVelocities start) {
        count = 0;
        for (int startIndex = 0; startIndex < start.count(); startIndex++) {
            knockback.update(tick.knockbacks(), start.applied(startIndex));
            for (int knockbackIndex = 0; knockbackIndex < knockback.count(); knockbackIndex++) {
                if (!fill(tick, start, startIndex, knockbackIndex)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean fill(Tick tick, PossibleVelocities start, int startIndex, int knockbackIndex) {
        for (int input = 0; input < tick.keys().possibleCount(); input++) {
            if (!fill(tick, start, startIndex, knockbackIndex, tick.keys().possible(input))) {
                return false;
            }
        }
        return true;
    }

    private boolean fill(Tick tick, PossibleVelocities start, int startIndex, int knockbackIndex, Input keys) {
        conditions.update(tick, keys);
        int unknown = conditions.unknown();
        int subset = 0;
        do {
            int chosen = conditions.certain() | subset;
            if (conditions.allows(chosen) && !add(tick, start, startIndex, knockbackIndex, keys, chosen)) {
                return false;
            }
            subset = (subset - unknown) & unknown;
        } while (subset != 0);
        return true;
    }

    private boolean add(
            Tick tick, PossibleVelocities start, int startIndex, int knockbackIndex, Input keys, int chosen) {
        if (count == MAX_BRANCHES) {
            return false;
        }
        if (count == branches.size()) {
            branches.add(new Branch());
        }
        branches.get(count++)
                .start(
                        startIndex,
                        start.area(startIndex),
                        start.applied(startIndex),
                        chosen,
                        tick.previous().onGround())
                .appliedThrough(knockback.appliedThrough(knockbackIndex))
                .ignoresKnockback(knockback.ignoresNewest(knockbackIndex))
                .spins(start.spins(startIndex))
                .keys(keys);
        return true;
    }

    public void simulateMax(Tick tick, PossibleVelocities start, Area movement) {
        count = 1;
        Branch max = branches.getFirst();
        max.start(0, start.area(0), start.applied(0), 0, tick.previous().onGround())
                .appliedThrough(tick.knockbacks().newestPossible())
                .ignoresKnockback(false)
                .spins(start.spins(0))
                .keys(Input.EMPTY);
        max.movement().set(movement);
    }

    public Branch get(int index) {
        return branches.get(index);
    }
}
