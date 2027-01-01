/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.state;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

public interface PossibleValues<T> {

    int possibleCount();

    T possible(int index);

    default boolean any(Predicate<? super T> condition) {
        return any(Predicate::test, condition);
    }

    default <A> boolean any(BiPredicate<? super A, ? super T> condition, A argument) {
        for (int index = 0; index < possibleCount(); index++) {
            if (condition.test(argument, possible(index))) {
                return true;
            }
        }
        return false;
    }

    default boolean all(Predicate<? super T> condition) {
        return all(Predicate::test, condition);
    }

    default <A> boolean all(BiPredicate<? super A, ? super T> condition, A argument) {
        for (int index = 0; index < possibleCount(); index++) {
            if (!condition.test(argument, possible(index))) {
                return false;
            }
        }
        return true;
    }

    default TriState matches(Predicate<? super T> condition) {
        return matches(Predicate::test, condition);
    }

    default <A> TriState matches(BiPredicate<? super A, ? super T> condition, A argument) {
        boolean first = condition.test(argument, possible(0));
        for (int index = 1; index < possibleCount(); index++) {
            if (condition.test(argument, possible(index)) != first) {
                return TriState.UNKNOWN;
            }
        }
        return TriState.of(first);
    }

    default TriState is(T value) {
        return matches(Objects::equals, value);
    }

    default TriState common(Function<? super T, TriState> of) {
        TriState common = of.apply(possible(0));
        for (int index = 1; index < possibleCount(); index++) {
            if (of.apply(possible(index)) != common) {
                return TriState.UNKNOWN;
            }
        }
        return common;
    }
}
