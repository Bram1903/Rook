/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.player;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.EntityContact;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.MovedBox;

import java.util.ArrayList;
import java.util.List;

final class EntityContacts {

    private final Entities entities;
    private final Vehicle vehicle;
    private final PlayerSize size;
    private final MutableBox bounds = MutableBox.empty();
    private final MutableBox posed = MutableBox.empty();
    private final MutableBox certainlyIn = MutableBox.empty();
    private final Displacement shellPush = new Displacement();
    private final Displacement unsentShellPush = new Displacement();
    private final List<TrackedEntity> near = new ArrayList<>();

    EntityContacts(Entities entities, Vehicle vehicle, PlayerSize size) {
        this.entities = entities;
        this.vehicle = vehicle;
        this.size = size;
    }

    void applyTo(Tick tick, MovedBox box, BlockCollision collision) {
        // Player.updatePlayerPose may lie the player flat ahead of the entities that tick after it
        size.smallestSwimmingBox(tick.current(), certainlyIn).deflate(SentPosition.THRESHOLD);
        tick.entityPush().rockets(tick.flight().maxRockets());
        entities.pushOn(pushedBox(tick, box), certainlyIn, vehicle.certainlyRidden(), tick.entityPush());
        bounds.set(box.bounds());
        tick.spin().mayBounce(tick.spin().spinning() && mayTouchEntity(bounds));
        if (tick.teleports().teleported()) {
            bounds.inflate(EntityContact.SHELL_PEEK); // a shell left behind may have changed its onGround last
        }
        shellPush.clear();
        entities.shellsPushOn(bounds, shellPush);
        shellPush.include(unsentShellPush);
        collision.pushed().add(shellPush);
        collision.fluids().pushed(collision.pushed());
    }

    void applyLoading(Tick tick, MutableBox box) {
        tick.entityPush().rockets(tick.flight().maxRockets());
        entities.pushOn(box, null, vehicle.certainlyRidden(), tick.entityPush());
        tick.spin().mayBounce(false);
    }

    // LivingEntity.tick takes a new scale at its end, and the entities that tick after the player push that box
    private MutableBox pushedBox(Tick tick, MovedBox box) {
        bounds.set(box.now());
        return size.grows() ? bounds.minmax(size.standingBox(tick.current(), posed)) : bounds;
    }

    // Shulker.onPeekAmountChange pushes behind sendPosition, and the shell may be gone before the next
    void tickSimulated(MovedBox box, boolean touched) {
        unsentShellPush.clear();
        if (touched) {
            entities.shellsPushOn(box.now(), unsentShellPush);
        }
    }

    private boolean mayTouchEntity(MutableBox box) {
        near.clear();
        entities.near(box, near);
        return !near.isEmpty();
    }

    static void clear(Tick tick) {
        tick.entityPush().clear();
        tick.spin().mayBounce(false);
    }
}
