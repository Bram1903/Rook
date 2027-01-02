/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import lombok.Getter;

// MouseHandler.turnPlayer and Entity.turn: a frame rotates the player by a whole number of times the GCD, which is the
// sensitivity, and rounds the rotation to a float. So a tick is a whole number of times too, but for those roundings
public final class MouseSensitivity {

    private static final double ROUNDING = 1.0E-3;
    private static final double MIN_GCD = gcd(0.0) * (1.0 - ROUNDING);
    private static final double MAX_GCD = gcd(1.0) * (1.0 + ROUNDING);

    private static final int FRAMES = 50; // of a tick, at 1000 a second
    private static final float MAX_SWING = 45.0F; // a mouse may go out and back within a tick
    private static final double PRODUCT_ROUNDING = 0x1.0p-22; // of a count and the GCD, twice for a mouse going back

    private static final int MISS = 2;
    private static final int MAX_MISSES = 16; // eight in a row, so not for a single odd rotation
    private static final double FOLLOWED = 20.0; // confidence in a row, in bits
    private static final double MULTIPLIED = 120.0; // every rotation fits a sensitivity with a multiple of the GCD too

    private final GcdRange gcd = new GcdRange();
    private final GcdSearch search = new GcdSearch(MIN_GCD, MAX_GCD);
    private final GcdConfidence confidence = new GcdConfidence();
    private final Span counts = new Span();

    // whether the last rotations fit. Not with the smooth camera, a controller, a mouse the system accelerates or the
    // zoom of some mods, which rotate by any amount
    @Getter
    private boolean followed;

    private int misses;

    public static double gcd(double sensitivity) {
        double scaled = sensitivity * 0.6F + 0.2F;
        return scaled * scaled * scaled * 8.0 * 0.15F;
    }

    public boolean known() {
        return !gcd.isEmpty();
    }

    public double gcd() {
        return gcd.middle();
    }

    // as in options.txt, from 0 to 1. The game shows twice as much, in percent
    public double sensitivity() {
        double scaled = Math.cbrt(gcd() / 8.0 / 0.15F);
        return Math.clamp((scaled - 0.2F) / 0.6F, 0.0, 1.0);
    }

    public TriState fits(float previous, float current) {
        double rotation = Math.abs((double) current - previous);
        if (rotation == 0.0) {
            return TriState.TRUE;
        }
        if (!followed || !gcd.collectCounts(rotation, rounding(previous, current), counts)) {
            return TriState.UNKNOWN;
        }
        return TriState.of(counts.contains(Math.rint(counts.middle())));
    }

    public double fitsByChance(float previous, float current) {
        double rotation = Math.abs((double) current - previous);
        return gcd.collectCounts(rotation, rounding(previous, current), counts) ? counts.width() : 1.0;
    }

    void rotated(float previous, float current) {
        double rotation = Math.abs((double) current - previous);
        double rounding = rounding(previous, current);
        if (rotation <= rounding) {
            return;
        }
        if (!followed) {
            search(rotation, rounding);
        }
        if (known() && gcd.collectCounts(rotation, rounding, counts)) {
            long count = (long) Math.rint(counts.middle());
            if (count > 0 && counts.contains(count)) {
                fit(rotation, rounding, count);
            } else {
                miss();
            }
        }
    }

    private void search(double rotation, double rounding) {
        search.rotated(rotation, rounding);
        if (search.found()) {
            gcd.set(search.gcd());
            follow();
        }
    }

    private void fit(double rotation, double rounding, long count) {
        misses = Math.max(0, misses - 1);
        confidence.add(count, counts);
        if (followed) {
            gcd.fit(rotation, rounding, count);
            if (confidence.bits() >= MULTIPLIED) {
                gcd.multiplyByCommonCount();
                confidence.clear();
            }
        } else if (confidence.bits() >= FOLLOWED) {
            follow();
        }
    }

    private void miss() {
        misses += MISS;
        confidence.clear();
        if (misses >= MAX_MISSES) {
            followed = false;
        }
    }

    private void follow() {
        followed = true;
        misses = 0;
        search.clear();
        confidence.clear();
    }

    private static double rounding(float previous, float current) {
        double store = Degrees.rounding(Math.max(Math.abs(previous), Math.abs(current)) + MAX_SWING) / 2.0;
        return FRAMES * store + Math.abs((double) current - previous) * PRODUCT_ROUNDING;
    }
}
