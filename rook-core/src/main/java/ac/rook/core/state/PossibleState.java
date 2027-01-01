/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.state;

import ac.rook.core.math.Span;

import java.util.Comparator;

// what the values a client may hold come to
public final class PossibleState {

    private PossibleState() {}

    public static TriState of(SplitState<TriState> state) {
        if (state.is(TriState.TRUE).isTrue()) {
            return TriState.TRUE;
        }
        return state.is(TriState.FALSE).isTrue() ? TriState.FALSE : TriState.UNKNOWN;
    }

    public static <T extends Number> void span(SplitState<T> state, Comparator<T> order, Span into) {
        into.set(state.min(order).doubleValue(), state.max(order).doubleValue());
    }
}
