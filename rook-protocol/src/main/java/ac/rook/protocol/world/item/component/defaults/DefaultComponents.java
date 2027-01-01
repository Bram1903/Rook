/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.defaults;

import ac.rook.protocol.codec.Buffer;

public final class DefaultComponents {
    private final Buffer values;
    private final int[] starts;
    private final int[] components;
    private final int[][] lists;

    public DefaultComponents(Buffer values, int[] starts, int[] components, int[][] lists) {
        this.values = values;
        this.starts = starts;
        this.components = components;
        this.lists = lists;
    }

    public int listCount() {
        return lists.length;
    }

    public int[] list(int list) {
        return lists[list];
    }

    public int component(int value) {
        return components[value];
    }

    public Buffer values() {
        return values;
    }

    public int start(int value) {
        return starts[value];
    }
}
