/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.item;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.protocol.world.item.component.value.consume.Consumable;
import ac.rook.protocol.world.item.component.value.consume.ItemUseAnimation;
import ac.rook.protocol.world.sound.SoundEvent;

import java.util.concurrent.ThreadLocalRandom;

// Consumable.shouldEmitParticlesAndSounds and emitParticlesAndSounds
record ConsumeSound(Consumable food) {

    private static final float START_FRACTION = 0.21875F;
    private static final int INTERVAL_TICKS = 4;

    boolean playsAfter(int ticks) {
        int all = (int) (food.consumeSeconds() * TickRate.TICKS_PER_SECOND);
        int left = all - ticks;
        return left > 0 && ticks > (int) (all * START_FRACTION) && left % INTERVAL_TICKS == 0;
    }

    void playFinished(ActionPackets packets) {
        SoundEvent sound = food.sound();
        if (sound != null) {
            packets.atPlayer(sound, 1.0F, Sounds.triangle(1.0F, 0.4F));
        }
        packets.atPlayer(Sounds.named("entity.player.burp"), 0.5F, Sounds.between(0.9F, 1.0F));
    }

    void play(ActionPackets packets) {
        SoundEvent sound = food.sound();
        if (sound == null) {
            return;
        }
        if (ItemUseAnimation.DRINK.equals(food.animation())) {
            packets.atPlayer(sound, 0.5F, Sounds.between(0.9F, 1.0F));
        } else {
            packets.atPlayer(
                    sound, ThreadLocalRandom.current().nextBoolean() ? 0.5F : 1.0F, Sounds.triangle(1.0F, 0.2F));
        }
    }
}
