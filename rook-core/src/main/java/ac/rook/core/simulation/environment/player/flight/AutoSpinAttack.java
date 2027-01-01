/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.flight;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.replica.movement.spin.RiptideRelease;
import ac.rook.core.player.replica.movement.spin.SpinAttack;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;

public final class AutoSpinAttack {

    private static final int AUTO_SPIN_ATTACK_TICKS = 20; // TridentItem.releaseUsing, startAutoSpinAttack(20, ...)

    private final SpinAttack spinAttack;
    private final Rain rain;
    private final ClientTicks ticks;
    private TriState wasInWater = TriState.FALSE;
    private TriState wasAutoSpinAttack = TriState.FALSE;
    private boolean mayHaveHopped;
    private long spinsUntil;

    public AutoSpinAttack(SpinAttack spinAttack, Rain rain, ClientTicks ticks) {
        this.spinAttack = spinAttack;
        this.rain = rain;
        this.ticks = ticks;
    }

    public void applySpin(Tick tick) {
        if (tick.spawn().newPlayer()) {
            spinsUntil = 0;
        }
        tick.spin().spinning(mayLaunch() || spins()).wasAutoSpinAttack(wasAutoSpinAttack);
        tick.spin().launch(mayLaunch() ? TriState.UNKNOWN : TriState.FALSE);
        boolean mayHop = mayLaunch() && tick.mayPushOff();
        tick.spin().mayHop(mayHop).mayHaveHopped(mayHaveHopped);
        tick.spin().mayHaveBounced(tick.spin().mayBounce());
        mayHaveHopped = mayHop;
        wasAutoSpinAttack = spinAttack.autoSpinAttack().is(true);
    }

    public void applyLaunch(Tick tick, double height) {
        RiptideRelease release = spinAttack.lastRelease();
        TriState inWater = tick.collision().water().touches();
        TriState entered = tick.collision().fluidsEntered().water().touches(); // before a teleport took it out
        boolean mayLaunch = mayLaunch()
                && (inWater.or(wasInWater).or(entered).canBeTrue() || rain.mayFallOn(tick.previous(), height));
        wasInWater = inWater;
        tick.spin().launch(mayLaunch ? TriState.UNKNOWN : TriState.FALSE);
        tick.spin().strength().set(release.minStrength(), release.maxStrength());
        if (mayLaunch) {
            spinsUntil = ticks.count() + AUTO_SPIN_ATTACK_TICKS;
        }
        tick.spin().spinning(spins()).mayBounce(spins() && tick.spin().mayBounce());
    }

    // whether the pose at the end of the last tick may have been that of a spin the server wrote
    public boolean mayBeFlat() {
        return wasAutoSpinAttack.canBeTrue();
    }

    private boolean spins() {
        return ticks.count() < spinsUntil;
    }

    private boolean mayLaunch() {
        RiptideRelease release = spinAttack.lastRelease();
        return release.tick() == ticks.count() && release.mayLaunch();
    }
}
