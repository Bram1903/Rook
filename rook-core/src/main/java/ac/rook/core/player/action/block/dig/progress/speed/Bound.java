/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress.speed;

import ac.rook.core.player.replica.status.attributes.Attributes;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.Attribute;

public enum Bound {
    MIN,
    MAX;

    public double of(Attributes attributes, Attribute attribute) {
        return this == MAX ? attributes.max(attribute) : attributes.min(attribute);
    }

    public int of(Effects effects, MobEffect effect) {
        return this == MAX ? effects.max(effect) : effects.min(effect);
    }

    public float of(float first, float second) {
        return this == MAX ? Math.max(first, second) : Math.min(first, second);
    }

    public Bound opposite() {
        return this == MAX ? MIN : MAX;
    }
}
