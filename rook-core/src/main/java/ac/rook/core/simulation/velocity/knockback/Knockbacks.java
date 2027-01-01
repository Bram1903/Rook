/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.knockback;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class Knockbacks {

    public static final long NONE = 0;

    private Knockback[] knockbacks = {new Knockback(), new Knockback()};

    @Getter
    private int count;

    public Knockbacks clear() {
        count = 0;
        return this;
    }

    public Knockback add() {
        if (count == knockbacks.length) {
            knockbacks = Arrays.copyOf(knockbacks, count * 2);
            for (int index = count; index < knockbacks.length; index++) {
                knockbacks[index] = new Knockback();
            }
        }
        return knockbacks[count++];
    }

    public Knockback get(int index) {
        return knockbacks[index];
    }

    public @Nullable Knockback findCertain() {
        Knockback newest = null;
        for (int index = 0; index < count; index++) {
            if (knockbacks[index].applied().isTrue()) {
                newest = knockbacks[index];
            }
        }
        return newest;
    }

    public @Nullable Knockback findPossible() {
        Knockback newest = null;
        for (int index = 0; index < count; index++) {
            if (knockbacks[index].applied().canBeTrue()) {
                newest = knockbacks[index];
            }
        }
        return newest;
    }

    public long newestCertain() {
        return number(findCertain());
    }

    public long newestPossible() {
        return number(findPossible());
    }

    public boolean anyUnknown() {
        return anyUnknown(NONE, Long.MAX_VALUE);
    }

    public boolean anyUnknown(long from, long through) {
        for (int index = 0; index < count; index++) {
            long number = knockbacks[index].number();
            if (knockbacks[index].applied() == TriState.UNKNOWN && number >= from && number <= through) {
                return true;
            }
        }
        return false;
    }

    // a spectator's stop is no push the client has to follow
    public boolean anyPush() {
        for (int index = 0; index < count; index++) {
            if (knockbacks[index].kind() != Knockback.Kind.SPECTATOR
                    && knockbacks[index].applied().canBeTrue()) {
                return true;
            }
        }
        return false;
    }

    public boolean mayApply(Knockback.Kind kind) {
        for (int index = 0; index < count; index++) {
            if (knockbacks[index].kind() == kind && knockbacks[index].applied().canBeTrue()) {
                return true;
            }
        }
        return false;
    }

    public double maxUpward() {
        double upward = 0.0;
        for (int index = 0; index < count; index++) {
            if (knockbacks[index].applied().canBeTrue()) {
                upward += Math.max(0.0, knockbacks[index].motion().y().max());
            }
        }
        return upward;
    }

    public double maxSideways() {
        double sideways = 0.0;
        for (int index = 0; index < count; index++) {
            if (knockbacks[index].applied().canBeTrue()) {
                Area motion = knockbacks[index].motion();
                sideways += Math.max(maxSpeed(motion.x()), maxSpeed(motion.z()));
            }
        }
        return sideways;
    }

    private static double maxSpeed(Span motion) {
        return Math.max(Math.abs(motion.min()), Math.abs(motion.max()));
    }

    private static long number(@Nullable Knockback knockback) {
        return knockback == null ? NONE : knockback.number();
    }
}
