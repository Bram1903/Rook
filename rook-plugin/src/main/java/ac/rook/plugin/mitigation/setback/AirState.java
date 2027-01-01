/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

// what changes how a player falls. A way simulated before a change of it is no longer the one vanilla goes
record AirState(boolean flies, boolean glides, boolean fallsSlowly, int levitation) {

    private static final int NO_LEVITATION = -1;

    static AirState of(ServerPlayer player) {
        MobEffectInstance levitation = player.getEffect(MobEffects.LEVITATION);
        return new AirState(
                player.getAbilities().flying,
                player.isFallFlying(),
                player.hasEffect(MobEffects.SLOW_FALLING),
                levitation == null ? NO_LEVITATION : levitation.getAmplifier());
    }
}
