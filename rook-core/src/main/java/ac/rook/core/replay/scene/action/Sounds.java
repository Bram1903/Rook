/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.sound.SoundEvent;

import java.util.concurrent.ThreadLocalRandom;

public final class Sounds {

    private Sounds() {}

    public static SoundEvent named(String name) {
        return SoundEvent.of(Identifier.withDefaultNamespace(name));
    }

    public static float between(float min, float max) {
        return min + ThreadLocalRandom.current().nextFloat() * (max - min);
    }

    // RandomSource.triangle
    public static float triangle(float mean, float deviation) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return mean + deviation * (random.nextFloat() - random.nextFloat());
    }
}
