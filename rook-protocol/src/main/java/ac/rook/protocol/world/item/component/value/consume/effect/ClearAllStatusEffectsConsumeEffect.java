/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume.effect;

public final class ClearAllStatusEffectsConsumeEffect implements ConsumeEffect {
    public static final ClearAllStatusEffectsConsumeEffect INSTANCE = new ClearAllStatusEffectsConsumeEffect();

    private ClearAllStatusEffectsConsumeEffect() {}

    @Override
    public String toString() {
        return "ClearAllStatusEffectsConsumeEffect";
    }
}
