/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity;

import ac.rook.core.math.MutableBox;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

import java.util.ArrayList;
import java.util.List;

final class NearContacts {

    private static final double AREA_MARGIN = 4.0;
    private static final int MAX_QUERIES = 200;

    private final List<TrackedEntity> all = new ArrayList<>();
    private final ContactList pushers = new ContactList();
    private final ContactList colliders = new ContactList();
    private final MutableBox area = MutableBox.empty();

    private int queries;

    void add(TrackedEntity entity) {
        all.add(entity);
        entity.onApproach(() -> addIfNear(entity));
        addIfNear(entity);
    }

    private void addIfNear(TrackedEntity entity) {
        if (entity.near || entity.isClearOf(area)) {
            return;
        }
        entity.near = true;
        pushers.add(entity);
        if (entity.contact().collides()) {
            colliders.add(entity);
        }
    }

    void remove(TrackedEntity entity) {
        if (all.remove(entity)) {
            entity.onApproach(null);
            pushers.remove(entity);
            colliders.remove(entity);
        }
    }

    ContactList pushers(AxisAlignedBox box) {
        moveArea(box);
        return pushers;
    }

    ContactList colliders(AxisAlignedBox box) {
        moveArea(box);
        return colliders;
    }

    private void moveArea(AxisAlignedBox box) {
        boolean covered =
                area.contains(box.minX(), box.minY(), box.minZ()) && area.contains(box.maxX(), box.maxY(), box.maxZ());
        if (covered && queries++ < MAX_QUERIES) {
            return;
        }
        queries = 0;
        area.set(box).inflate(AREA_MARGIN);
        pushers.clear();
        colliders.clear();
        for (int index = 0; index < all.size(); index++) {
            TrackedEntity entity = all.get(index);
            entity.near = false;
            addIfNear(entity);
        }
    }
}
