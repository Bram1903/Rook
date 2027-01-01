/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.firework;

import java.util.List;

public record Fireworks(int flightDuration, List<FireworkExplosion> explosions) {
    public Fireworks {
        explosions = List.copyOf(explosions);
    }
}
