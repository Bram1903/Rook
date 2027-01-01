/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume.effect;

public record TeleportRandomlyConsumeEffect(float diameter, boolean directionalParticles) implements ConsumeEffect {
    public static TeleportRandomlyConsumeEffect of(float diameter) {
        return new TeleportRandomlyConsumeEffect(diameter, true);
    }
}
