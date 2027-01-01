/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.use.UseEffects;

import java.util.function.Predicate;

public final class SprintConditions {

    private SprintConditions() {}

    // LocalPlayer.shouldStopRunSprinting and shouldStopSwimSprinting
    public static boolean stops(RookPlayer player) {
        SimulationResult result = player.simulation().result();
        return isChecked(result) && !any(result, Branch::sprinting);
    }

    // LocalPlayer.aiStep before 1.21.5, which stops a slow player and under water starts it again with no packet
    public static boolean mayRestart(RookPlayer player) {
        SimulationResult result = player.simulation().result();
        Tick tick = result.tick();
        boolean maySprintUnderWater = tick.mover() == Mover.PLAYER
                && tick.sprint().sprinting().isTrue()
                && tick.fluid().mayBeUnderWater();
        return maySprintUnderWater
                && (!result.checked() || any(result, branch -> branch.sprinting() && branch.crouching()));
    }

    // LocalPlayer.canStartSprinting, where it needs more than a sprint that goes on
    public static boolean cannotStart(RookPlayer player) {
        SimulationResult result = player.simulation().result();
        if (!isChecked(result)) {
            return false;
        }
        Tick tick = result.tick();
        if (tick.usingItem().isTrue() && !mayRunUsing(player.inventory().usingItem())) {
            return true;
        }
        boolean glides = tick.flight().wasFallFlying().isTrue()
                && tick.flight().fallFlying().isTrue();
        boolean sneaks = !any(result, branch -> branch.sprinting() && !branch.crouching());
        return !tick.fluid().mayBeUnderWater() && (glides || sneaks);
    }

    // LocalPlayer.isSlowDueToUsingItem
    private static boolean mayRunUsing(UsingItem usingItem) {
        for (int index = 0; index < usingItem.possibleCount(); index++) {
            SlotContents hand = usingItem.handInUse(index);
            for (int stack = 0; hand != null && stack < hand.possibleCount(); stack++) {
                UseEffects effects = hand.possible(stack).get(DataComponentType.USE_EFFECTS);
                if (hand.predicted() || effects != null && effects.canSprint()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isChecked(SimulationResult result) {
        Tick tick = result.tick();
        return result.checked()
                && result.branchCount() > 0
                && tick.mover() == Mover.PLAYER
                && tick.sprint().sprinting().isTrue()
                && !tick.spin().mayBounce()
                && !tick.spawn().newPlayer()
                && tick.otherCamera().isFalse()
                && !tick.teleports().teleported()
                && !tick.vehicle().dismounted()
                && tick.vehicle().passenger().isFalse()
                && tick.spectator().isFalse();
    }

    private static boolean any(SimulationResult result, Predicate<Branch> condition) {
        for (int index = 0; index < result.branchCount(); index++) {
            if (condition.test(result.branch(index))) {
                return true;
            }
        }
        return false;
    }
}
