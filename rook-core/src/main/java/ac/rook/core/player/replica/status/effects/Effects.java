/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.effects;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.effect.MobEffect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Effects {

    public static final int ABSENT = -1;

    private static final int STEW_AMPLIFIER = 0; // SuspiciousStewEffects.Entry.createEffectInstance
    private static final Comparator<Integer> ORDER = Comparator.naturalOrder();

    private final List<SplitState<Integer>> amplifiers = new ArrayList<>(TrackedEffects.TRACKED.size());
    private final List<EatenStew> stews = new ArrayList<>();

    public Effects(Transactions transactions) {
        for (int index = 0; index < TrackedEffects.TRACKED.size(); index++) {
            amplifiers.add(transactions.splitState(ABSENT));
        }
    }

    public boolean tracks(MobEffect effect) {
        return TrackedEffects.index(effect) >= 0;
    }

    public TriState has(MobEffect effect) {
        TriState sent = amplifiers(effect).is(ABSENT).not();
        return mayHaveEaten(effect) ? sent.or(TriState.UNKNOWN) : sent;
    }

    public int min(MobEffect effect) {
        return amplifiers(effect).min(ORDER);
    }

    public int max(MobEffect effect) {
        int sent = amplifiers(effect).max(ORDER);
        return mayHaveEaten(effect) ? Math.max(sent, STEW_AMPLIFIER) : sent;
    }

    public boolean mayHaveEaten(MobEffect effect) {
        for (int index = 0; index < stews.size(); index++) {
            if (stews.get(index).hasEffect(effect)) {
                return true;
            }
        }
        return false;
    }

    // what the server sent
    public SplitState<Integer> amplifiers(MobEffect effect) {
        int index = TrackedEffects.index(effect);
        if (index < 0) {
            throw new IllegalArgumentException("Not a tracked effect: " + effect);
        }
        return amplifiers.get(index);
    }

    SplitState<Integer> amplifiers(int index) {
        return amplifiers.get(index);
    }

    void eat(EatenStew stew) {
        stews.add(stew);
    }

    void endStew(EatenStew stew) {
        stews.remove(stew);
    }
}
