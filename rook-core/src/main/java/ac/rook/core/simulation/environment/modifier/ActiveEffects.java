/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.modifier;

import ac.rook.core.math.Span;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.PossibleState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.effect.MobEffect;

import java.util.Comparator;

public final class ActiveEffects {

    private static final Comparator<Integer> INTEGERS = Comparator.naturalOrder();

    private TriState weaving = TriState.FALSE;

    public void applyTo(Tick tick, Effects effects) {
        applyAmplifier(effects, MobEffect.JUMP_BOOST, tick.effects().jumpBoost());
        applyAmplifier(effects, MobEffect.LEVITATION, tick.effects().levitation());
        tick.effects().slowFalling(has(effects, MobEffect.SLOW_FALLING));
        tick.effects().blindness(has(effects, MobEffect.BLINDNESS));
        tick.effects().dolphinsGrace(has(effects, MobEffect.DOLPHINS_GRACE));
        tick.effects().wasWeaving(weaving);
        weaving = has(effects, MobEffect.WEAVING);
    }

    private static void applyAmplifier(Effects effects, MobEffect effect, Span into) {
        PossibleState.span(effects.amplifiers(effect), INTEGERS, into);
        if (effects.mayHaveEaten(effect)) {
            into.include(effects.max(effect));
        }
    }

    private static TriState has(Effects effects, MobEffect effect) {
        TriState sent = effects.amplifiers(effect).is(Effects.ABSENT).not();
        return effects.mayHaveEaten(effect) ? sent.or(TriState.UNKNOWN) : sent;
    }
}
