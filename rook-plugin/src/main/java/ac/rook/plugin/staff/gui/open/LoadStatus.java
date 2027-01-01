/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.open;

sealed interface LoadStatus<V> {

    record Pending<V>() implements LoadStatus<V> {}

    record Done<V>(V values) implements LoadStatus<V> {}

    record Failed<V>() implements LoadStatus<V> {}
}
