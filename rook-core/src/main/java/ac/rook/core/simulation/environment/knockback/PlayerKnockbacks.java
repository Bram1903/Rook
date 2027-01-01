/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.knockback;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.connection.update.PendingUpdates;
import ac.rook.core.player.replica.movement.velocity.Velocity;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;

import java.util.Objects;

public final class PlayerKnockbacks {

    private final PendingUpdates<Velocity> velocities;

    public PlayerKnockbacks(PendingUpdates<Velocity> velocities) {
        this.velocities = velocities;
    }

    public void applyTo(Tick tick, MutableBox player, float minHeight, float maxHeight) {
        Knockbacks knockbacks = tick.knockbacks().clear();
        for (int index = 0; index < velocities.count(); index++) {
            Velocity velocity = velocities.get(index);
            Knockback knockback = knockbacks.add().sentAt(velocity.sentAt());
            switch (velocity.kind()) {
                case SET -> motion(knockback.set(velocity.number(), Knockback.Kind.SET, velocity.applied()), velocity);
                case ADD -> motion(knockback.set(velocity.number(), Knockback.Kind.ADD, velocity.applied()), velocity);
                case HOOK_PULL -> hookPull(knockback, velocity, tick, minHeight, maxHeight);
                case RAVAGER_ROAR -> KnockbackSource.ravagerRoar(knockback, velocity, player);
                case SPECTATOR ->
                    motion(knockback.set(velocity.number(), Knockback.Kind.SPECTATOR, velocity.applied()), velocity);
            }
        }
    }

    private static void motion(Knockback knockback, Velocity velocity) {
        knockback.motion().set(velocity.x(), velocity.y(), velocity.z());
    }

    private static void hookPull(Knockback knockback, Velocity pull, Tick tick, float minHeight, float maxHeight) {
        PossiblePosition angler = pull.sourcePosition();
        if (angler == null) {
            knockback.set(pull.number(), Knockback.Kind.ADD, pull.applied());
            return;
        }
        knockback.set(pull.number(), Knockback.Kind.HOOK_PULL, pull.applied());
        KnockbackSource.hookPull(knockback, angler, Objects.requireNonNull(pull.hook()), tick, minHeight, maxHeight);
    }
}
