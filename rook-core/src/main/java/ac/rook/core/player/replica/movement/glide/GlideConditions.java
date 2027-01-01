/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.glide;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.spin.RiptideRelease;
import ac.rook.protocol.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

public final class GlideConditions {

    private final RookPlayer player;

    public GlideConditions(RookPlayer player) {
        this.player = player;
    }

    public boolean mayStart() {
        return player.glider().canGlideUsingEquipment().canBeTrue()
                && mayBeInAir()
                && player.vehicle().riding().canBeFalse()
                && player.effects().has(MobEffect.LEVITATION).canBeFalse()
                && player.abilities().flying().is(true).canBeFalse();
    }

    // LivingEntity.canGlide and Player.tryToStartFallFlying, what is certain when the start arrives
    public @Nullable String cause() {
        if (player.glider().canGlideUsingEquipment().isFalse()) {
            return "no glider";
        }
        if (player.vehicle().riding().isTrue()) {
            return "riding";
        }
        if (player.abilities().flying().is(true).isTrue()) {
            return "flying";
        }
        return player.effects().has(MobEffect.LEVITATION).isTrue() ? "levitating" : null;
    }

    // LocalPlayer.tryToStartFallFlying, a new player stands on nothing yet, and one whose camera was away moved unseen
    private boolean mayBeInAir() {
        return !player.positions().current().onGround()
                || player.clientLoad().loadedThisTick()
                || player.trackers().simulation().movedUnseen()
                || mayHop();
    }

    private boolean mayHop() {
        RiptideRelease release = player.spinAttack().lastRelease();
        return release.tick() == player.ticks().count() + 1 && release.mayLaunch();
    }
}
