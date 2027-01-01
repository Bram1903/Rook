/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress.speed;

import ac.rook.core.player.replica.status.attributes.Attributes;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.Attribute;
import lombok.Getter;

public final class PossibleModifiers implements MiningModifiers {

    private final Bound bound;
    private final Attributes attributes;
    private final Effects effects;

    @Getter
    private boolean onGround;

    private TriState eyeInWater = TriState.UNKNOWN;

    public PossibleModifiers(Bound bound, Attributes attributes, Effects effects) {
        this.bound = bound;
        this.attributes = attributes;
        this.effects = effects;
    }

    public PossibleModifiers at(boolean ground, TriState water) {
        onGround = ground;
        eyeInWater = water;
        return this;
    }

    @Override
    public double efficiency() {
        return bound.of(attributes, Attribute.MINING_EFFICIENCY);
    }

    @Override
    public int haste() {
        int haste = bound.of(effects, MobEffect.HASTE);
        int conduitPower = bound.of(effects, MobEffect.CONDUIT_POWER);
        if (haste == Effects.ABSENT && conduitPower == Effects.ABSENT) {
            return Effects.ABSENT;
        }
        return Math.max(Math.max(haste, 0), Math.max(conduitPower, 0));
    }

    @Override
    public int fatigue() {
        return bound.opposite().of(effects, MobEffect.MINING_FATIGUE);
    }

    @Override
    public double breakSpeed() {
        return bound.of(attributes, Attribute.BLOCK_BREAK_SPEED);
    }

    @Override
    public double underwaterSpeed() {
        if (eyeInWater.isFalse()) {
            return 1.0;
        }
        float submerged = (float) bound.of(attributes, Attribute.SUBMERGED_MINING_SPEED);
        return eyeInWater.isTrue() ? submerged : bound.of(1.0F, submerged);
    }
}
