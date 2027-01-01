/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.status.effect;

import java.time.Duration;

public sealed interface EffectTime {

    record Left(Duration time) implements EffectTime {}

    record Endless() implements EffectTime {}

    // the server's tick rate changed since the effect began, and it counts in ticks
    record Unknown() implements EffectTime {}
}
