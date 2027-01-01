/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.entity;

import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

public final class UserEntityTypes {
    private static final int[] NO_IDS = new int[0];
    private static final @Nullable EntityType[] NO_TYPES = new EntityType[0];
    private static final int FIRST_CAPACITY = 64;
    private static final int GOLDEN_RATIO = 0x9E3779B9;

    private int[] ids = NO_IDS;
    private @Nullable EntityType[] types = NO_TYPES;
    private int size;
    private int shift;

    public @Nullable EntityType entityType(int entityId) {
        if (size == 0) {
            return null;
        }
        return types[slot(entityId)];
    }

    public void put(int entityId, EntityType entityType) {
        if (types.length == 0) {
            resize(FIRST_CAPACITY);
        }
        int slot = slot(entityId);
        if (types[slot] == null) {
            // half full at most, so a run of taken slots stays short
            if (size == types.length / 2) {
                resize(types.length * 2);
                slot = slot(entityId);
            }
            ids[slot] = entityId;
            size++;
        }
        types[slot] = entityType;
    }

    public void remove(int entityId) {
        if (size == 0) {
            return;
        }
        int slot = slot(entityId);
        if (types[slot] != null) {
            closeGap(slot);
            size--;
        }
    }

    public void clear() {
        if (size > 0) {
            Arrays.fill(types, null);
            size = 0;
        }
    }

    private int home(int entityId) {
        return (entityId * GOLDEN_RATIO) >>> shift;
    }

    private int slot(int entityId) {
        int mask = types.length - 1;
        int slot = home(entityId);
        while (types[slot] != null && ids[slot] != entityId) {
            slot = (slot + 1) & mask;
        }
        return slot;
    }

    // an entry further along the run moves back where its home lies at or before the gap
    private void closeGap(int gap) {
        int mask = types.length - 1;
        int next = (gap + 1) & mask;
        while (types[next] != null) {
            if (((next - home(ids[next])) & mask) >= ((next - gap) & mask)) {
                ids[gap] = ids[next];
                types[gap] = types[next];
                gap = next;
            }
            next = (next + 1) & mask;
        }
        types[gap] = null;
    }

    private void resize(int capacity) {
        int[] oldIds = ids;
        @Nullable EntityType[] oldTypes = types;
        ids = new int[capacity];
        types = new EntityType[capacity];
        shift = Integer.numberOfLeadingZeros(capacity) + 1;
        for (int slot = 0; slot < oldTypes.length; slot++) {
            EntityType entityType = oldTypes[slot];
            if (entityType != null) {
                int free = slot(oldIds[slot]);
                ids[free] = oldIds[slot];
                types[free] = entityType;
            }
        }
    }
}
