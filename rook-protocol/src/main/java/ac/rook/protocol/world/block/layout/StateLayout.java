/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.layout;

import ac.rook.protocol.world.block.property.resolve.PooledProperty;

import java.util.List;

public final class StateLayout {

    private final PropertyIndex index;
    private final int[] strides;
    private final int[] sizes;
    private final int places;

    public StateLayout(List<PooledProperty> properties, PropertyIndex index) {
        int[] strides = new int[properties.size()];
        int[] sizes = new int[properties.size()];
        int places = 1;
        for (int property = properties.size() - 1; property >= 0; property--) {
            strides[property] = places;
            sizes[property] = properties.get(property).size();
            places = Math.multiplyExact(places, sizes[property]);
        }

        this.index = index;
        this.strides = strides;
        this.sizes = sizes;
        this.places = places;
    }

    public PropertyIndex index() {
        return index;
    }

    public int places() {
        return places;
    }

    public int valueIndex(int place, int property) {
        return place / strides[property] % sizes[property];
    }

    public int placeWith(int place, int property, int valueIndex) {
        return place + (valueIndex - valueIndex(place, property)) * strides[property];
    }
}
