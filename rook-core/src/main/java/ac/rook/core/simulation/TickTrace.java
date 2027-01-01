/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.velocity.PossibleVelocities;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record TickTrace(SimulationResult result) {

    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        if (!result.checked()) {
            lines.add("not checked: " + result.uncheckedReason().description());
        } else {
            lines.add(String.format(
                    Locale.ROOT,
                    "checked: %d of %d branches fit, offset %.6f",
                    result.fitted(),
                    result.branchCount(),
                    result.offset()));
        }
        lines.add(result.mover().description() + ", sent " + result.sentMovement());
        if (result.tick().minJumpDelay() > 0) {
            lines.add("jump delay of at least " + result.tick().minJumpDelay());
        }
        lines.add("starts from " + areas(result.start()));
        for (int index = 0; index < result.branchCount(); index++) {
            lines.add(branch(result.branch(index)));
        }
        lines.add("next " + areas(result.next()));
        return lines;
    }

    private static String branch(Branch branch) {
        return String.format(
                Locale.ROOT,
                "  branch from %d, keys %s%s%s%s%s%s%s%s%s%s%s%s%s%s%s%s%s: movement %s, after move %s, %s %.6f",
                branch.startIndex(),
                branch.keysText(),
                branch.crouching() ? ", moving slowly" : "",
                branch.usingItem() ? ", using an item" : "",
                branch.sprinting() ? ", sprinting" : "",
                branch.sprintSpeed() ? ", sprint speed" : "",
                branch.jumps() ? ", jumps" : "",
                branch.attackSlowed() ? ", slowed by an attack" : "",
                branch.launches() ? ", launching a riptide" : "",
                branch.flying() ? ", flying" : "",
                branch.fallFlying() ? ", gliding" : "",
                medium(branch),
                branch.swimsUp() ? ", swimming up" : "",
                branch.stuck() ? ", stuck" : "",
                branch.pushedOut() ? ", pushed out of a block" : "",
                branch.pushed() ? ", pushed by a block" : "",
                branch.hidden() ? ", sending no position" : "",
                knockback(branch),
                branch.movement(),
                branch.afterMove(),
                branch.fits() ? "fits at" : "offset",
                branch.offset());
    }

    private static String medium(Branch branch) {
        if (branch.swimming()) {
            return ", swimming";
        }
        if (branch.inWater()) {
            return ", in water";
        }
        return branch.inLava() ? ", in lava" : "";
    }

    private static String knockback(Branch branch) {
        if (branch.ignoresKnockback()) {
            return ", ignoring a knockback";
        }
        if (branch.appliedThrough() > branch.appliedBefore()) {
            return ", taking the knockback through " + branch.appliedThrough();
        }
        return "";
    }

    private static String areas(PossibleVelocities velocities) {
        if (velocities.isEmpty()) {
            return "nothing";
        }
        StringBuilder areas = new StringBuilder();
        for (int index = 0; index < velocities.count(); index++) {
            areas.append(index == 0 ? "" : " | ").append(index).append(": ").append(velocities.area(index));
        }
        return areas.toString();
    }
}
