/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.move;

import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.Sounds;
import ac.rook.protocol.world.sound.SoundEvent;

import java.util.concurrent.ThreadLocalRandom;

// Entity.playAmethystStepSound
final class AmethystChime {

    private static final SoundEvent CHIME = Sounds.named("block.amethyst_block.chime");
    private static final int TICKS_BETWEEN = 20;

    private final ActionPackets packets;
    private float intensity;
    private int ticksSince = TICKS_BETWEEN;

    AmethystChime(ActionPackets packets) {
        this.packets = packets;
    }

    void tick() {
        ticksSince++;
    }

    void play() {
        if (ticksSince < TICKS_BETWEEN) {
            return;
        }
        intensity = Math.min(1.0F, intensity * (float) Math.pow(0.997, ticksSince) + 0.07F);
        float pitch = 0.5F + intensity * ThreadLocalRandom.current().nextFloat() * 1.2F;
        packets.atPlayer(CHIME, 0.1F + intensity * 1.2F, pitch);
        ticksSince = 0;
    }
}
