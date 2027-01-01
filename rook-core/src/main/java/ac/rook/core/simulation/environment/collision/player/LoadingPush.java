/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.player;

import ac.rook.core.entity.Entities;
import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.BlockCollisionQuery;

// how far blocks pushed a player whose level still loads, which its first tick sends. What it was pushed out of does
// not push it again
final class LoadingPush {

    private final BlockCollisionQuery collisionQuery;
    private final Entities entities;
    private final Displacement total = new Displacement();
    private final Displacement minPush = new Displacement();
    private final Displacement maxPush = new Displacement();
    private final MutableBox moved = MutableBox.empty();

    LoadingPush(BlockCollisionQuery collisionQuery, Entities entities) {
        this.collisionQuery = collisionQuery;
        this.entities = entities;
    }

    void clear() {
        total.clear();
    }

    void tick(MutableBox accepted, BlockCollision into) {
        moved.set(accepted).move(total.x().min(), total.y().min(), total.z().min());
        boolean slime = push(minPush);
        moved.set(accepted).move(total.x().max(), total.y().max(), total.z().max());
        slime |= push(maxPush);
        add(minPush.x(), maxPush.x(), total.x(), into.pushed().x());
        add(minPush.y(), maxPush.y(), total.y(), into.pushed().y());
        add(minPush.z(), maxPush.z(), total.z(), into.pushed().z());
        into.pushedBySlime(slime);
    }

    private boolean push(Displacement into) {
        collisionQuery.findPushes(moved, into);
        boolean slime = collisionQuery.slimeMayPush(moved);
        entities.shellsPushOn(moved, into);
        return slime;
    }

    private static void add(Span minPush, Span maxPush, Span total, Span pushed) {
        pushed.set(minPush).include(maxPush);
        total.set(
                Math.min(total.min() + minPush.min(), total.max() + maxPush.min()),
                Math.max(total.min() + minPush.max(), total.max() + maxPush.max()));
    }

    void drain(Displacement pushed) {
        pushed.add(total);
        total.clear();
    }
}
