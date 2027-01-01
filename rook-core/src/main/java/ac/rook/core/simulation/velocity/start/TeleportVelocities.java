/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.start;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.AcceptedTeleport;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;

final class TeleportVelocities {

    private final Area area = new Area();

    boolean collect(Tick tick, PossibleVelocities previous, PossibleVelocities into) {
        AcceptedTeleport teleport = tick.teleports().accepted();
        long knockbacksBefore = teleport.knockbacksBefore();
        into.clear();
        if (!teleport.addsToAny()) {
            area.set(teleport.motionX(), teleport.motionY(), teleport.motionZ());
            into.add(area, knockbacksBefore, tick.spin().spinning());
            return true;
        }
        if (!teleport.motionKnown()) {
            return false;
        }
        for (int index = 0; index < previous.count(); index++) {
            long applied = previous.applied(index);
            if (anyBetween(tick.knockbacks(), applied, knockbacksBefore)) {
                return false;
            }
            add(teleport, previous.area(index));
            into.add(area, Math.max(applied, knockbacksBefore), previous.spins(index));
        }
        return !into.isEmpty();
    }

    private static boolean anyBetween(Knockbacks knockbacks, long after, long through) {
        for (int index = 0; index < knockbacks.count(); index++) {
            long number = knockbacks.get(index).number();
            if (number > after && number <= through) {
                return true;
            }
        }
        return false;
    }

    private void add(AcceptedTeleport teleport, Area velocity) {
        double rotated = teleport.rotatesMotion() ? maxLength(velocity) : Double.NaN;
        add(area.x(), velocity.x(), teleport.addsToX(), teleport.motionX(), rotated);
        add(area.y(), velocity.y(), teleport.addsToY(), teleport.motionY(), rotated);
        add(area.z(), velocity.z(), teleport.addsToZ(), teleport.motionZ(), rotated);
    }

    private static void add(Span into, Span velocity, boolean adds, double motion, double rotated) {
        if (!adds) {
            into.set(motion);
            return;
        }
        if (Double.isNaN(rotated)) {
            into.set(velocity);
        } else {
            into.set(-rotated, rotated);
        }
        into.add(motion, motion);
    }

    private static double maxLength(Area velocity) {
        double x = maxLength(velocity.x());
        double y = maxLength(velocity.y());
        double z = maxLength(velocity.z());
        return Math.sqrt(x * x + y * y + z * z);
    }

    private static double maxLength(Span axis) {
        return Math.max(Math.abs(axis.min()), Math.abs(axis.max()));
    }
}
