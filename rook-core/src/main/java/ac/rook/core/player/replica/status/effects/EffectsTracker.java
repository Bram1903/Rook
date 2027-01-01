/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.effects;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.RemoveMobEffect;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateMobEffect;

import java.util.Arrays;

public final class EffectsTracker {

    public static final int MAX_AMPLIFIER = 255; // MobEffectInstance's constructor

    private final RookPlayer player;
    private final Effects effects;
    private final int[] newest = new int[TrackedEffects.TRACKED.size()];

    public EffectsTracker(RookPlayer player) {
        this.player = player;
        this.effects = player.effects();

        Arrays.fill(newest, Effects.ABSENT);
    }

    public void updateMobEffect(UpdateMobEffect packet, AfterContext context) {
        int index = TrackedEffects.index(packet.effect());
        if (index >= 0 && player.isOwn(packet.entityId(), context)) {
            int amplifier = Math.clamp(packet.amplifier(), 0, MAX_AMPLIFIER);
            if (amplifier < newest[index]) { // MobEffectInstance.tickClient, a tick ahead of the server
                effects.amplifiers(index).mayBeSetByClient(amplifier);
            }
            set(index, amplifier);
        }
    }

    public void removeMobEffect(RemoveMobEffect packet, AfterContext context) {
        int index = TrackedEffects.index(packet.effect());
        if (index >= 0 && player.isOwn(packet.entityId(), context)) {
            set(index, Effects.ABSENT);
        }
    }

    public void newPlayer(AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        for (int index = 0; index < newest.length; index++) {
            set(index, Effects.ABSENT);
        }
    }

    private void set(int index, int amplifier) {
        if (newest[index] != amplifier) {
            newest[index] = amplifier;
            effects.amplifiers(index).set(amplifier);
        }
    }
}
