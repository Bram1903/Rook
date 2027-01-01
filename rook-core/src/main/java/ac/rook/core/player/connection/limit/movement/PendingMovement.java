/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit.movement;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.Attribute;

import java.util.ArrayList;
import java.util.List;

final class PendingMovement {

    static final long NONE = SplitState.CONFIRMED;

    private static final List<MobEffect> EFFECTS =
            List.of(MobEffect.JUMP_BOOST, MobEffect.LEVITATION, MobEffect.SLOW_FALLING, MobEffect.DOLPHINS_GRACE);
    private static final List<Attribute> ATTRIBUTES =
            List.of(Attribute.MOVEMENT_SPEED, Attribute.JUMP_STRENGTH, Attribute.GRAVITY);

    private final RookPlayer player;
    private final List<SplitState<?>> changes = new ArrayList<>();

    PendingMovement(RookPlayer player) {
        this.player = player;

        changes.add(player.gameMode().state());
        changes.add(player.abilities().flying());
        changes.add(player.abilities().mayFly());
        EFFECTS.forEach(effect -> changes.add(player.effects().amplifiers(effect)));
        ATTRIBUTES.forEach(attribute -> changes.add(player.attributes().value(attribute)));
    }

    // a rider sends no position but that of the vehicle it steers
    boolean moved() {
        return player.positions().current().positionSent()
                || player.vehicle().moves().current().sent();
    }

    // also while the player stands still, as one does that holds it back
    long knockback() {
        return appliesKnockback() ? player.velocities().pendingPing() : NONE;
    }

    boolean appliesKnockback() {
        return onFoot() && !player.health().deadOrDying().newest();
    }

    private boolean onFoot() {
        return player.vehicle().riding().isFalse();
    }

    long change() {
        long oldest = Math.min(
                player.vehicle().updates().pendingPing(),
                player.fireworkRockets().pendingEnd());
        if (!onFoot()) {
            oldest = Math.min(oldest, player.velocities().pendingPing());
        }
        for (int index = 0; index < changes.size(); index++) {
            oldest = Math.min(oldest, changes.get(index).pendingPing());
        }
        return oldest;
    }
}
